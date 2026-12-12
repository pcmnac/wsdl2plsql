package io.github.pcmnac.wsdl2plsql.parser;

import com.predic8.schema.Any;
import com.predic8.schema.Attribute;
import com.predic8.schema.ComplexContent;
import com.predic8.schema.ComplexType;
import com.predic8.schema.Derivation;
import com.predic8.schema.Element;
import com.predic8.schema.Extension;
import com.predic8.schema.Group;
import com.predic8.schema.GroupRef;
import com.predic8.schema.ModelGroup;
import com.predic8.schema.Schema;
import com.predic8.schema.SchemaComponent;
import com.predic8.schema.SimpleContent;
import com.predic8.schema.TypeDefinition;
import com.predic8.wsdl.Types;
import groovy.namespace.QName;
import io.github.pcmnac.wsdl2plsql.Context;
import io.github.pcmnac.wsdl2plsql.exception.ParsingException;
import io.github.pcmnac.wsdl2plsql.type.RawXmlElement;
import java.util.ArrayList;
import java.util.List;

/**
 * Flattens the content model of a complex type (sequence, choice, all, nested groups and type
 * extension) into the list of elements that become record fields or function parameters.
 *
 * <p>A wildcard ({@code xs:any}) becomes a raw XML field. Whatever cannot be represented (group
 * references, attributes, simple content, repeating groups) is reported through {@link
 * Context#unsupported(String)}: generation fails with a message naming the construct, instead of
 * silently producing a request that lacks it.
 */
final class ContentModel {

  /** An element and whether the caller may leave it out. */
  record Particle(Element element, boolean optional) {}

  private ContentModel() {}

  static List<Particle> elementsOf(Context context, ComplexType type) {
    List<Particle> particles = new ArrayList<>();
    collect(context, type, particles);
    List<String> names = new ArrayList<>();
    for (Particle particle : particles) {
      if (!(particle.element() instanceof RawXmlElement)) {
        names.add(particle.element().getName());
      }
    }
    for (Particle particle : particles) {
      if (particle.element() instanceof RawXmlElement raw) {
        raw.getSiblings().addAll(names);
      }
    }
    return particles;
  }

  /** The attributes of a complex type, own and inherited by extension. */
  static List<Attribute> attributesOf(ComplexType type) {
    if (type == null) {
      throw new ParsingException("An element refers to a complex type the WSDL does not define.");
    }
    List<Attribute> attributes = type.getAllAttributes();
    return attributes != null ? attributes : List.of();
  }

  /**
   * For places that cannot carry attributes (the body of a request or response itself): rejects the
   * type when it declares any.
   */
  static void rejectAttributes(Context context, ComplexType type) {
    if (type != null && type.getModel() instanceof SimpleContent) {
      context.unsupported(
          describe(type)
              + " has simple content, which is not supported on the message element itself.");
    }
    for (Attribute attribute : attributesOf(type)) {
      context.unsupported(
          "attribute '"
              + attribute.getName()
              + "' of "
              + describe(type)
              + " is not supported on the message element itself.");
    }
  }

  private static void collect(Context context, ComplexType type, List<Particle> out) {
    SchemaComponent model = type.getModel();
    String owner = describe(type);

    if (model instanceof SimpleContent) {
      // its text becomes a field of the record (see TypesParser); there are no child elements
      return;
    } else if (model instanceof ComplexContent complexContent) {
      Derivation derivation = complexContent.getDerivation();
      if (derivation instanceof Extension extension) {
        ComplexType base = findBase(context, extension.getBase());
        if (base != null) {
          collect(context, base, out);
        }
        if (extension.getModel() instanceof ModelGroup group) {
          flatten(context, group, false, owner, out);
        } else if (extension.getModel() != null) {
          context.unsupported(owner + " extends a type with " + extension.getModel() + ".");
        }
      } else if (derivation != null) {
        context.unsupported(owner + " derives by restriction of a complex type.");
      }
    } else if (model instanceof ModelGroup group) {
      flatten(context, group, false, owner, out);
    } else if (model instanceof GroupRef ref) {
      expand(context, ref, owner, out);
    }
  }

  private static void flatten(
      Context context, ModelGroup group, boolean optional, String owner, List<Particle> out) {
    boolean choice = "choice".equals(group.getElementName().toString());
    for (SchemaComponent particle : group.getParticles()) {
      if (particle instanceof Element element) {
        boolean optionalElement =
            optional || choice || "0".equals(String.valueOf(element.getMinOccurs()));
        out.add(new Particle(element, optionalElement));
      } else if (particle instanceof ModelGroup nested) {
        if (repeats(nested)) {
          context.unsupported(owner + " has a repeating xs:" + nested.getElementName() + " group.");
        }
        boolean nestedOptional =
            optional || choice || "0".equals(String.valueOf(nested.getMinOccurs()));
        flatten(context, nested, nestedOptional, owner, out);
      } else if (particle instanceof Any) {
        long already = out.stream().filter(p -> p.element() instanceof RawXmlElement).count();
        out.add(
            new Particle(new RawXmlElement(already == 0 ? "any" : "any" + (already + 1)), true));
      } else if (particle instanceof GroupRef ref) {
        expand(context, ref, owner, out);
      }
    }
  }

  /**
   * A named group is expanded in place. The reference's own minOccurs is not exposed by the parser
   * library, so the group is treated as present and only the elements' own occurrence applies.
   */
  private static void expand(Context context, GroupRef ref, String owner, List<Particle> out) {
    Group group = findGroup(context, ref.getRef());
    if (group == null) {
      context.unsupported(
          owner + " references the xs:group '" + ref.getRef() + "', which is not defined.");
    } else if (group.getModel() instanceof ModelGroup model) {
      flatten(context, model, false, owner, out);
    }
  }

  private static Group findGroup(Context context, QName name) {
    for (Types types : context.getDefs().getTypes()) {
      if (types == null) {
        continue;
      }
      for (Schema schema : types.getAllSchemas()) {
        Group group = schema.getGroup(name);
        if (group != null) {
          return group;
        }
      }
    }
    return null;
  }

  private static boolean repeats(ModelGroup group) {
    String max = String.valueOf(group.getMaxOccurs());
    return "unbounded".equals(max) || (!max.isEmpty() && Integer.parseInt(max) > 1);
  }

  /** The base type of a simple-content extension, or null when the type has no simple content. */
  static QName simpleContentBase(Context context, ComplexType type) {
    if (type == null || !(type.getModel() instanceof SimpleContent content)) {
      return null;
    }
    if (content.getDerivation() instanceof Extension extension) {
      return extension.getBase();
    }
    context.unsupported(describe(type) + " restricts a type with simple content.");
    return null;
  }

  private static ComplexType findBase(Context context, QName baseQName) {
    for (Types types : context.getDefs().getTypes()) {
      if (types == null) {
        continue;
      }
      for (Schema schema : types.getAllSchemas()) {
        TypeDefinition definition = schema.getType(baseQName);
        if (definition instanceof ComplexType complexType) {
          return complexType;
        }
      }
    }
    return null;
  }

  private static String describe(ComplexType type) {
    return "complex type '" + (type.getName() != null ? type.getName() : "(anonymous)") + "'";
  }
}
