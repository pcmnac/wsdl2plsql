package io.github.pcmnac.wsdl2plsql.type.def;

import com.predic8.schema.SimpleType;
import com.predic8.schema.restriction.BaseRestriction;
import com.predic8.schema.restriction.StringRestriction;
import com.predic8.schema.restriction.facet.EnumerationFacet;
import com.predic8.schema.restriction.facet.Facet;
import com.predic8.schema.restriction.facet.FractionDigits;
import com.predic8.schema.restriction.facet.LengthFacet;
import com.predic8.schema.restriction.facet.MaxExclusiveFacet;
import com.predic8.schema.restriction.facet.MaxInclusiveFacet;
import com.predic8.schema.restriction.facet.MaxLengthFacet;
import com.predic8.schema.restriction.facet.MinExclusiveFacet;
import com.predic8.schema.restriction.facet.MinInclusiveFacet;
import com.predic8.schema.restriction.facet.MinLengthFacet;
import com.predic8.schema.restriction.facet.PatternFacet;
import com.predic8.schema.restriction.facet.TotalDigitsFacet;
import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.type.validation.FacetValidator;
import io.github.pcmnac.wsdl2plsql.type.validation.InValidator;
import io.github.pcmnac.wsdl2plsql.type.validation.InputValidator;
import io.github.pcmnac.wsdl2plsql.util.K;
import io.github.pcmnac.wsdl2plsql.util.U;
import java.util.Set;

public class SimpleTypeDef extends XsdTypeDef {
  private static final Set<String> NUMERIC =
      Set.of(
          "decimal",
          "double",
          "float",
          "byte",
          "int",
          "integer",
          "long",
          "negativeInteger",
          "nonNegativeInteger",
          "nonPositiveInteger",
          "positiveInteger",
          "short",
          "unsignedLong",
          "unsignedInt",
          "unsignedShort",
          "unsignedByte");

  private InputValidator inputValidator;

  private int maxSize;

  private XsdTypeDef baseType;

  public SimpleTypeDef(Context context, SimpleType simpleType) {
    super(context, baseOf(simpleType));

    baseType = new XsdTypeDef(context, baseOf(simpleType));

    BaseRestriction baseRestriction = simpleType.getRestriction();
    if (baseRestriction == null) {
      // xs:list and xs:union: sent as plain text (a list is its items separated by spaces).
      return;
    }
    boolean numeric = NUMERIC.contains(baseOf(simpleType).getLocalPart());

    InValidator inValidator = null;
    for (Facet facet : baseRestriction.getFacets()) {
      if (facet.getValue() == null) {
        throw new ParsingException("A facet of simple type has no value.");
      }
      if (baseRestriction instanceof StringRestriction && facet instanceof EnumerationFacet) {
        if (inValidator == null) {
          inValidator = new InValidator(getContext());
        }
        maxSize = Math.max(maxSize, facet.getValue().length());
        inValidator.addValidValue("'" + facet.getValue() + "'");
      }
    }

    FacetValidator validator = new FacetValidator(getContext(), inValidator);
    for (Facet facet : baseRestriction.getFacets()) {
      String v = facet.getValue();
      if (facet instanceof LengthFacet) {
        validator.setLength(v);
      } else if (facet instanceof MinLengthFacet) {
        validator.setMinLength(v);
      } else if (facet instanceof MaxLengthFacet) {
        validator.setMaxLength(v);
      } else if (facet instanceof PatternFacet) {
        validator.addPattern(v);
      } else if (numeric && facet instanceof MinInclusiveFacet) {
        validator.setMinInclusive(v);
      } else if (numeric && facet instanceof MaxInclusiveFacet) {
        validator.setMaxInclusive(v);
      } else if (numeric && facet instanceof MinExclusiveFacet) {
        validator.setMinExclusive(v);
      } else if (numeric && facet instanceof MaxExclusiveFacet) {
        validator.setMaxExclusive(v);
      } else if (numeric && facet instanceof TotalDigitsFacet) {
        validator.setTotalDigits(v);
      } else if (numeric && facet instanceof FractionDigits) {
        validator.setFractionDigits(v);
      }
    }
    if (!validator.isEmpty()) {
      inputValidator = validator;
    }
  }

  private static QName baseOf(SimpleType simpleType) {
    if (simpleType.getRestriction() == null) {
      return new QName(K.Uri.XML_SCHEMA, "string");
    }
    if (simpleType.getRestriction().getBase() == null) {
      throw new ParsingException(
          "Simple type '" + simpleType.getName() + "' restricts no base type.");
    }
    return simpleType.getRestriction().getBase();
  }

  public InputValidator getInputValidator() {
    return inputValidator;
  }

  public XsdTypeDef getBaseType() {
    return baseType;
  }

  @Override
  public String emit() {
    String size = maxSize != 0 ? "(" + maxSize + ")" : null;

    return U.baseTypeToPlType(getXsdType(), getContext(), size);
  }
}
