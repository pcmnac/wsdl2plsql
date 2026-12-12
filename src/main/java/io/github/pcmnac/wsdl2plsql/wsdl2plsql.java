package io.github.pcmnac.wsdl2plsql;

import com.predic8.wsdl.Definitions;
import com.predic8.wsdl.WSDLParser;
import io.github.pcmnac.wsdl2plsql.emitter.impl.DefaultKeywordEmitter;
import io.github.pcmnac.wsdl2plsql.emitter.impl.DefaultSymbolNameEmitter;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.parser.OperationsParser;
import io.github.pcmnac.wsdl2plsql.parser.TypesParser;
import io.github.pcmnac.wsdl2plsql.type.Function;
import io.github.pcmnac.wsdl2plsql.util.K;
import io.github.pcmnac.wsdl2plsql.writer.FunctionBodyWriter;
import io.github.pcmnac.wsdl2plsql.writer.SpecWriter;
import io.github.pcmnac.wsdl2plsql.writer.TestsWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import org.apache.commons.cli.BasicParser;
import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.HelpFormatter;
import org.apache.commons.cli.MissingOptionException;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.OptionBuilder;
import org.apache.commons.cli.Options;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class wsdl2plsql implements Runnable {
  private String wsdlUrl;
  private String packageName;
  private String destDir;
  private int operationsPerPackage;
  private String[] operations;
  private String[] services;
  private boolean debuggingOutput;

  /** {@code K.Protocol} constant, or null to pick the newest version the WSDL declares. */
  private volatile String soapProtocol;

  private volatile boolean lenient;

  private static final Logger L = LoggerFactory.getLogger(wsdl2plsql.class);

  public wsdl2plsql(
      String wsdlUrl,
      String packageName,
      String destDir,
      String[] services,
      String[] operations,
      int operationsPerPackage,
      boolean debuggingOutput) {
    this.wsdlUrl = wsdlUrl;
    this.packageName = packageName;
    this.destDir = destDir;
    this.operations = operations;
    this.services = services;
    this.operationsPerPackage = operationsPerPackage;
    this.debuggingOutput = debuggingOutput;
  }

  /** Skip, with a warning, the schema constructs that cannot be generated instead of failing. */
  public wsdl2plsql withLenient(boolean lenient) {
    this.lenient = lenient;
    return this;
  }

  /**
   * Forces a SOAP version.
   *
   * @param soapVersion {@code "1.1"}, {@code "1.2"} or null/{@code "auto"} for the newest version
   *     the WSDL declares
   */
  public wsdl2plsql withSoapVersion(String soapVersion) {
    if (soapVersion == null || soapVersion.isBlank() || "auto".equalsIgnoreCase(soapVersion)) {
      this.soapProtocol = null;
    } else if ("1.1".equals(soapVersion)) {
      this.soapProtocol = K.Protocol.SOAP_1_1;
    } else if ("1.2".equals(soapVersion)) {
      this.soapProtocol = K.Protocol.SOAP_1_2;
    } else {
      throw new IllegalArgumentException(
          "Unknown SOAP version '" + soapVersion + "': use 1.1, 1.2 or auto.");
    }
    return this;
  }

  @Override
  public void run() {
    try {
      generate();
    } catch (ParsingException e) {
      throw e;
    } catch (RuntimeException e) {
      throw failure(e);
    }
  }

  private void generate() {
    WSDLParser parser = new WSDLParser();

    File destination = new File(destDir);
    if (!destination.isDirectory() && !destination.mkdirs()) {
      throw new IllegalStateException("Cannot create the destination directory " + destDir);
    }

    L.info("Parsing WSDL from " + wsdlUrl);
    Definitions defs;
    try {
      defs = parser.parse(wsdlUrl);
    } catch (RuntimeException e) {
      Throwable root = e;
      while (root.getCause() != null) {
        root = root.getCause();
      }
      throw new ParsingException(
          "The WSDL could not be read (" + wsdlUrl + "): " + root.getMessage(), e);
    }

    Context context = new Context(defs);

    context.setServices(services);
    context.setPackageName(packageName);
    // With no explicit version, the newest one the WSDL declares wins (1.2 over 1.1).
    context.resolveProtocol(
        soapProtocol == null ? K.Protocol.SOAP_1_2 : soapProtocol, soapProtocol != null);
    context.setDebuggingMode(debuggingOutput);
    context.setLenient(lenient);

    context.setKeywordEmitter(new DefaultKeywordEmitter());
    context.setSymbolNameEmitter(new DefaultSymbolNameEmitter());

    try {
      FileWriter specFileWriter = null;
      FileWriter bodyWriter = null;
      FileWriter testsWriter = null;

      TypesParser typesParser = new TypesParser(context);
      typesParser.parse();

      OperationsParser operationsParser = new OperationsParser(context);
      operationsParser.parse();

      int parts = 1;

      List<Function> allFunctions = context.getPlFunctions();

      if (operations == null || operations.length == 0) {

        if (operationsPerPackage > 0) {
          parts = (int) Math.ceil((double) allFunctions.size() / operationsPerPackage);
        }

        if (parts == 1) {

          operations = new String[allFunctions.size()];
          for (int i = 0; i < allFunctions.size(); i++) {
            operations[i] = allFunctions.get(i).getElement().getName();
          }
        }
      }

      int places = (int) Math.log10(parts + 1) + 1;
      String pattern = "";
      for (int j = 0; j < places; j++) {
        pattern += "0";
      }
      NumberFormat numberFormat = new DecimalFormat(pattern);

      for (int i = 0; i < parts; i++) {
        try {
          if (parts > 1) {
            operations = new String[operationsPerPackage];

            for (int j = i * operationsPerPackage;
                j < Math.min(i * operationsPerPackage + operationsPerPackage, allFunctions.size());
                j++) {
              operations[j - i * operationsPerPackage] = allFunctions.get(j).getElement().getName();
            }

            context.setPackageName(packageName + "_part" + numberFormat.format(i + 1));
          } else {
            context.setPackageName(packageName);
          }

          for (String functionName : operations) {
            if (functionName != null) {
              context.makeElegible(functionName.trim());
            }
          }

          File specFileName =
              new File(
                  destDir + File.separator + context.getPackageName().toUpperCase() + "_spc.sql");
          File bodyFileName =
              new File(destDir + File.separator + context.getPackageName().toUpperCase() + ".sql");
          File testsFileName =
              new File(
                  destDir + File.separator + context.getPackageName().toUpperCase() + "_test.sql");

          specFileWriter = new FileWriter(specFileName);
          bodyWriter = new FileWriter(bodyFileName);
          testsWriter = new FileWriter(testsFileName);

          FunctionBodyWriter functionBodyWriter = new FunctionBodyWriter(context);
          bodyWriter.write(functionBodyWriter.write());

          SpecWriter specWriter = new SpecWriter(context);
          specFileWriter.write(specWriter.write());

          TestsWriter testWriter = new TestsWriter(context);
          testsWriter.write(testWriter.write());

          L.info(
              String.format(
                  "WSDL parsed successfully!%n%nFiles generated:%n  - %s%n  - %s%n  - %s",
                  specFileName.getCanonicalPath(),
                  bodyFileName.getCanonicalPath(),
                  testsFileName.getCanonicalPath()));

          context.clear();
        } catch (Exception e) {
          throw failure(e);
        } finally {
          try {
            specFileWriter.close();
          } catch (Exception e) {
          }

          try {
            bodyWriter.close();
          } catch (Exception e) {
          }

          try {
            testsWriter.close();
          } catch (Exception e) {
          }
        }
      }

    } catch (Exception e) {
      throw failure(e);
    }
  }

  /**
   * A WSDL that is incomplete or inconsistent is reported as a {@link ParsingException} that says
   * what is wrong; anything else is a defect and keeps its stack trace.
   */
  private static RuntimeException failure(Exception e) {
    Throwable root = e;
    for (Throwable t = e; t != null; t = t.getCause()) {
      if (t instanceof ParsingException parsing) {
        return parsing;
      }
      root = t;
    }
    if (root.getClass().getName().startsWith("com.predic8.soamodel.")) {
      return new ParsingException("The WSDL is not consistent: " + root.getMessage());
    }
    if ((root instanceof IllegalArgumentException
            || root.getClass().getName().endsWith("GroovyCastException"))
        && String.valueOf(root.getMessage()).contains("QName")) {
      return new ParsingException(
          "The WSDL has an empty or invalid name or reference: " + root.getMessage());
    }
    return new RuntimeException("\nError generating PL/SQL code", e);
  }

  @SuppressWarnings("static-access")
  public static void main(String[] args) {
    Options options = new Options();

    Option inputOption =
        OptionBuilder //
            .withArgName("src") //
            .hasArg() //
            .withLongOpt("wsdl-input") //
            .withDescription(
                "The location of the WSDL file (it can be a local path or an URL).") //
            .create("i");
    options.addOption(inputOption);

    Option nameOption =
        OptionBuilder //
            .withArgName("name") //
            .hasArg() //
            .withLongOpt("package-name") //
            .withDescription("PL/SQL Package Name.") //
            .create("n");
    options.addOption(nameOption);
    options.addOption(
        OptionBuilder //
            .withArgName("path") //
            .hasArg() //
            .withLongOpt("output-dir") //
            .withDescription("Output directory.") //
            .create("o"));

    options.addOption(
        OptionBuilder //
            .withLongOpt("help") //
            .withDescription("Show this help.") //
            .create("h"));

    options.addOption(
        OptionBuilder //
            .withArgName("n") //
            .hasArg() //
            .withLongOpt("operations-per-package") //
            .withDescription(
                "Number of operations per package. Use this for WSDLs containing many operations to avoid PL/SQL errors related to program size.") //
            .create("p"));

    options.addOption(
        OptionBuilder //
            .withArgName("o1,o2...") //
            .hasArg() //
            .withLongOpt("wsdl-operations") //
            .withDescription(
                "Comma-separated list of operations to be included in the generation task.") //
            .create("wo"));

    options.addOption(
        OptionBuilder //
            .withArgName("path") //
            .hasArg() //
            .withLongOpt("wsdl-operations-list-path") //
            .withDescription(
                "Path to a *.properties file with the list of operations (one per line) to be included in the generation task.") //
            .create("wop"));

    options.addOption(
        OptionBuilder //
            .withArgName("s1,s2...") //
            .hasArg() //
            .withLongOpt("wsdl-services") //
            .withDescription(
                "Comma-separated list of services to be included in the generation task.") //
            .create("ws"));

    options.addOption(
        OptionBuilder //
            .withArgName("path") //
            .hasArg() //
            .withLongOpt("wsdl-services-list-path") //
            .withDescription(
                "Path to a *.properties file with the list of services (one per line) to be included in the generation task.") //
            .create("wsp"));

    options.addOption(
        OptionBuilder //
            .withLongOpt("debug") //
            .withDescription("Generates client with debugging output") //
            .create("d"));

    options.addOption(
        OptionBuilder //
            .withArgName("1.1|1.2|auto") //
            .hasArg() //
            .withLongOpt("soap-version") //
            .withDescription(
                "SOAP version of the generated client. Default 'auto': 1.2 when the WSDL has a SOAP 1.2 binding, else 1.1.") //
            .create("s"));

    options.addOption(
        OptionBuilder //
            .withLongOpt("lenient") //
            .withDescription(
                "Skip (with a warning) schema constructs that cannot be generated, such as xs:any or attributes, instead of failing.") //
            .create("l"));

    options.addOption(
        OptionBuilder //
            .withLongOpt("version") //
            .withDescription("Print the version and exit.") //
            .create("v"));

    CommandLineParser parser = new BasicParser();
    try {
      CommandLine line = parser.parse(options, args);

      if (line.hasOption('v')) {
        String v = wsdl2plsql.class.getPackage().getImplementationVersion();
        System.out.println("wsdl2plsql " + (v == null ? "(development build)" : v));
        return;
      }

      if (line.hasOption('h')) {
        // automatically generate the help statement
        HelpFormatter formatter = new HelpFormatter();

        formatter.printHelp(120, "java -jar wsdl2plsql.jar", "", options, "", true);
        return;
      }

      List<Option> missingOptions = new ArrayList<Option>();

      if (!line.hasOption('i')) {
        missingOptions.add(inputOption);
      }

      if (!line.hasOption('n')) {
        missingOptions.add(nameOption);
      }

      if (!missingOptions.isEmpty()) {
        throw new MissingOptionException(missingOptions);
      }

      String wsdl = line.getOptionValue("i");
      String packageName = line.getOptionValue('n');
      String dest = line.getOptionValue('o', ".");

      int operationsPerPackage = 0;
      List<String> operations = new ArrayList<String>();

      if (line.hasOption("wo")) {
        operations.addAll(Arrays.asList(line.getOptionValue("wo").split(",")));
      }

      if (line.hasOption("wop")) {
        Properties properties = new Properties();

        properties.load(new FileInputStream(line.getOptionValue("wop")));

        operations.addAll(properties.stringPropertyNames());
      }

      if (line.hasOption('p')) {
        operationsPerPackage = Integer.parseInt(line.getOptionValue('p'));
      }

      String[] ops = new String[operations.size()];

      List<String> services = new ArrayList<String>();

      if (line.hasOption("ws")) {
        services.addAll(Arrays.asList(line.getOptionValue("ws").split(",")));
      }

      if (line.hasOption("wsp")) {
        Properties properties = new Properties();

        properties.load(new FileInputStream(line.getOptionValue("wsp")));

        services.addAll(properties.stringPropertyNames());
      }

      String[] srvs = new String[services.size()];

      boolean debugging = line.hasOption("d");
      String soapVersion = line.getOptionValue("s", "auto");

      wsdl2plsql wsdl2plsql =
          new wsdl2plsql(
              wsdl,
              packageName,
              dest,
              services.toArray(srvs),
              operations.toArray(ops),
              operationsPerPackage,
              debugging);
      wsdl2plsql.withSoapVersion(soapVersion);
      wsdl2plsql.withLenient(line.hasOption("l"));

      try {
        wsdl2plsql.run();
      } catch (Exception e) {
        Throwable root = e;
        while (root.getCause() != null) {
          root = root.getCause();
        }
        L.error("Generation failed: {}", root.getMessage());
        if (debugging) {
          L.error("Stack trace", e);
        }
        System.exit(1);
      }
    } catch (Exception exp) {
      // oops, something went wrong
      L.error("Parsing failed.  Reason: " + exp.getMessage() + "\n");

      // automatically generate the help statement
      HelpFormatter formatter = new HelpFormatter();

      formatter.printHelp(120, "java -jar wsdl2plsql.jar", "", options, "", true);
    }
  }
}
