package io.github.pcmnac.wsdl2plsql.writer;

import static org.assertj.core.api.Assertions.assertThat;

import com.predic8.wsdl.Definitions;
import com.predic8.wsdl.WSDLParser;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.emitter.impl.DefaultKeywordEmitter;
import io.github.pcmnac.wsdl2plsql.emitter.impl.DefaultSymbolNameEmitter;
import io.github.pcmnac.wsdl2plsql.parser.OperationsParser;
import io.github.pcmnac.wsdl2plsql.parser.TypesParser;
import io.github.pcmnac.wsdl2plsql.util.K;
import java.io.IOException;
import org.junit.jupiter.api.Test;

public class FunctionBodyWriterTest {

  @Test
  public void debuggingOutputCanBeTurnedOn() throws IOException {
    Context c = makeContext();
    c.setDebuggingMode(true);

    String output = new FunctionBodyWriter(c).write();

    assertThat(output).as("debugging (dbms_output) calls").contains("dbms_output");
  }

  @Test
  public void debuggingOutputCanBeTurnedOff() throws IOException {
    Context c = makeContext();
    c.setDebuggingMode(false);

    String output = new FunctionBodyWriter(c).write();

    assertThat(output).as("debugging (dbms_output) calls").doesNotContain("dbms_output");
  }

  @Test
  public void shouldProvideSoapFaultMessageInSqlErrm() throws IOException {
    Context context = makeContext();

    final String output = new FunctionBodyWriter(context).write();

    final String expected =
        "raise_application_error(-20001, dbms_lob.substr(ex_soap_fault.m_faultstring, 2000, 1));";

    assertThat(output).contains(expected);
  }

  @Test
  public void handleParsingErrors() throws IOException {
    // Target code:
    // pr_post(wp_url, wl_request, '', wl_response_status, wl_response_text);
    // begin
    //     wl_response := XMLTYPE.createXml(wl_response_text);
    // exception
    //     when err_xml_parsing then
    //         raise_application_error(-20001, 'HTTP request failed with status ' ||
    // wl_response_status);
    // end;
    Context context = makeContext();

    final String output = new FunctionBodyWriter(context).write();

    assertThat(output)
        .contains(
            "pr_post(wp_url, wl_request, 'https://oracle-base.com/webservices/server.php/ws_add', wl_response_status, wl_response_text)");
    assertThat(output).contains("when err_xml_parsing then");
    assertThat(output)
        .contains(
            "raise_application_error(-20001, 'HTTP request failed with status ' || wl_response_status)");
  }

  private Context makeContext() {
    WSDLParser parser = new WSDLParser();

    Definitions defs =
        parser.parse(
            Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream("sample-service.wsdl"));

    Context context = new Context(defs);

    context.setServices(new String[] {"Calculator"});
    context.setPackageName("pk_sample");
    context.resolveProtocol(K.Protocol.SOAP_1_2);
    context.setDebuggingMode(false);

    context.setKeywordEmitter(new DefaultKeywordEmitter());
    context.setSymbolNameEmitter(new DefaultSymbolNameEmitter());

    TypesParser typesParser = new TypesParser(context);
    typesParser.parse();

    OperationsParser operationsParser = new OperationsParser(context);
    operationsParser.parse();

    context.makeElegible("ws_addRequestType");

    return context;
  }
}
