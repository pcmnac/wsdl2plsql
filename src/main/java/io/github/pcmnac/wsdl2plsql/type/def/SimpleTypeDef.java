package io.github.pcmnac.wsdl2plsql.type.def;

import com.predic8.schema.SimpleType;
import com.predic8.schema.restriction.BaseRestriction;
import com.predic8.schema.restriction.StringRestriction;
import com.predic8.schema.restriction.facet.EnumerationFacet;
import com.predic8.schema.restriction.facet.Facet;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.type.validation.InValidator;
import io.github.pcmnac.wsdl2plsql.type.validation.InputValidator;
import io.github.pcmnac.wsdl2plsql.util.U;

public class SimpleTypeDef extends XsdTypeDef {
  private InputValidator inputValidator;

  private int maxSize;

  private XsdTypeDef baseType;

  public SimpleTypeDef(Context context, SimpleType simpleType) {
    super(context, simpleType.getRestriction().getBase());

    baseType = new XsdTypeDef(context, simpleType.getRestriction().getBase());

    BaseRestriction baseRestriction = simpleType.getRestriction();
    if (baseRestriction instanceof StringRestriction) {
      InValidator inValidator = null;

      for (Facet facet : baseRestriction.getFacets()) {
        if (facet instanceof EnumerationFacet) {
          if (inValidator == null) {
            inValidator = new InValidator(getContext());
            inputValidator = inValidator;
          }
          maxSize = Math.max(maxSize, facet.getValue().length());
          inValidator.addValidValue("'" + facet.getValue() + "'");
        }
      }
    }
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
