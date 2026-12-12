package io.github.pcmnac.wsdl2plsql.type.validation;

import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.emitter.IKeywordEmitter;
import io.github.pcmnac.wsdl2plsql.util.SB;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Input checks derived from the XSD facets of a simple type: enumeration (delegated to {@link
 * InValidator}), length, minLength, maxLength, pattern, and minimum/maximum (inclusive or
 * exclusive) for numeric types. Each check raises {@code err_input_validation} before the request
 * is built.
 */
public class FacetValidator extends BaseInputValidator {
  private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?");

  /**
   * Constructs Oracle regular expressions cannot express: Unicode properties and categories, XML
   * name classes and character class subtraction.
   */
  private static final Pattern UNSUPPORTED_REGEX = Pattern.compile("\\\\[pPiIcC]|-\\[");

  private final InValidator enumeration;
  private Integer length;
  private Integer minLength;
  private Integer maxLength;
  private final List<String> patterns = new ArrayList<>();
  private String minInclusive;
  private String maxInclusive;
  private String minExclusive;
  private String maxExclusive;
  private Integer totalDigits;
  private Integer fractionDigits;

  public FacetValidator(Context context, InValidator enumeration) {
    super(context);
    this.enumeration = enumeration;
  }

  public boolean isEmpty() {
    return enumeration == null
        && length == null
        && minLength == null
        && maxLength == null
        && patterns.isEmpty()
        && minInclusive == null
        && maxInclusive == null
        && minExclusive == null
        && maxExclusive == null
        && totalDigits == null
        && fractionDigits == null;
  }

  public void setLength(String v) {
    length = parseLength(v);
  }

  public void setMinLength(String v) {
    minLength = parseLength(v);
  }

  public void setMaxLength(String v) {
    maxLength = parseLength(v);
  }

  public void addPattern(String regex) {
    if (UNSUPPORTED_REGEX.matcher(regex).find()) {
      getContext().warn("pattern facet '" + regex + "' (Oracle regular expressions lack it)");
      return;
    }
    patterns.add(regex);
  }

  public void setMinInclusive(String v) {
    minInclusive = number(v, "minInclusive");
  }

  public void setMaxInclusive(String v) {
    maxInclusive = number(v, "maxInclusive");
  }

  public void setMinExclusive(String v) {
    minExclusive = number(v, "minExclusive");
  }

  public void setMaxExclusive(String v) {
    maxExclusive = number(v, "maxExclusive");
  }

  public void setTotalDigits(String v) {
    totalDigits = parseLength(v);
  }

  public void setFractionDigits(String v) {
    fractionDigits = parseLength(v);
  }

  private Integer parseLength(String v) {
    try {
      int n = Integer.parseInt(v.trim());
      return n >= 0 ? n : null;
    } catch (NumberFormatException e) {
      getContext().warn("length facet '" + v + "'");
      return null;
    }
  }

  private String number(String v, String facet) {
    String t = v == null ? "" : v.trim();
    if (!NUMBER.matcher(t).matches()) {
      getContext().warn(facet + " facet '" + v + "'");
      return null;
    }
    return t;
  }

  @Override
  public String emit(int indent, String varName) {
    SB snippet = new SB();
    IKeywordEmitter ke = getContext().getKeywordEmitter();

    if (enumeration != null) {
      snippet.a(enumeration.emit(indent, varName));
    }
    if (length != null) {
      check(
          snippet,
          indent,
          "LENGTH(" + varName + ") <> " + length,
          varName + " must have exactly " + length + " characters.");
    }
    if (minLength != null) {
      check(
          snippet,
          indent,
          "LENGTH(" + varName + ") < " + minLength,
          varName + " must have at least " + minLength + " characters.");
    }
    if (maxLength != null) {
      check(
          snippet,
          indent,
          "LENGTH(" + varName + ") > " + maxLength,
          varName + " must have at most " + maxLength + " characters.");
    }
    if (!patterns.isEmpty()) {
      List<String> groups = new ArrayList<>();
      for (String p : patterns) {
        groups.add("(" + p + ")");
      }
      String regex = "^(" + String.join("|", groups) + ")$";
      check(
          snippet,
          indent,
          ke.not() + " REGEXP_LIKE(" + varName + ", '" + regex.replace("'", "''") + "')",
          varName + " does not match the required pattern.");
    }
    if (minInclusive != null) {
      check(
          snippet,
          indent,
          varName + " < " + minInclusive,
          varName + " must be >= " + minInclusive + ".");
    }
    if (maxInclusive != null) {
      check(
          snippet,
          indent,
          varName + " > " + maxInclusive,
          varName + " must be <= " + maxInclusive + ".");
    }
    if (minExclusive != null) {
      check(
          snippet,
          indent,
          varName + " <= " + minExclusive,
          varName + " must be > " + minExclusive + ".");
    }
    if (maxExclusive != null) {
      check(
          snippet,
          indent,
          varName + " >= " + maxExclusive,
          varName + " must be < " + maxExclusive + ".");
    }
    if (totalDigits != null) {
      // Digits of the value without the sign, the decimal separator or leading zeros.
      String digits =
          "REGEXP_REPLACE(REPLACE(TO_CHAR(ABS("
              + varName
              + "), 'TM9', 'NLS_NUMERIC_CHARACTERS=''.,'''), '.', ''), '^0+(.)', '\\1')";
      check(
          snippet,
          indent,
          "LENGTH(" + digits + ") > " + totalDigits,
          varName + " must have at most " + totalDigits + " digits.");
    }
    if (fractionDigits != null) {
      check(
          snippet,
          indent,
          varName + " <> ROUND(" + varName + ", " + fractionDigits + ")",
          varName + " must have at most " + fractionDigits + " decimal places.");
    }
    return snippet.toString();
  }

  private void check(SB snippet, int indent, String condition, String message) {
    IKeywordEmitter ke = getContext().getKeywordEmitter();
    snippet.l(indent, "%s %s %s", ke.ifKey(), condition, ke.then());
    snippet.l(
        indent + 1,
        "%s(%s, '%s');",
        ke.raiseApplicationError(),
        getContext().getInputValidationException().getNumber(),
        message.replace("'", "''"));
    snippet.l(indent, "%s %s;", ke.end(), ke.ifKey());
  }

  /**
   * A value that passes the numeric and length facets, for the generated test script. Null when
   * only a pattern constrains it (a regular expression cannot be turned into a sample), so the
   * caller falls back to its default.
   */
  @Override
  public String sampleValue() {
    if (enumeration != null) {
      return enumeration.sampleValue();
    }
    if (minInclusive != null) {
      return minInclusive;
    }
    if (maxInclusive != null) {
      return maxInclusive;
    }
    if (minExclusive != null) {
      return new BigDecimal(minExclusive).add(BigDecimal.ONE).toPlainString();
    }
    if (maxExclusive != null) {
      return new BigDecimal(maxExclusive).subtract(BigDecimal.ONE).toPlainString();
    }
    if (!patterns.isEmpty()) {
      return null;
    }
    if (length != null || minLength != null || maxLength != null) {
      int n = length != null ? length : minLength != null ? Math.max(minLength, 1) : 1;
      if (maxLength != null) {
        n = Math.min(n, maxLength);
      }
      return "'" + "a".repeat(n) + "'";
    }
    return null;
  }

  @Override
  public String errorMessage(String varName) {
    return enumeration != null ? enumeration.errorMessage(varName) : varName + " is invalid.";
  }
}
