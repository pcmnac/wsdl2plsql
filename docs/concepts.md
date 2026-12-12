---
description: "How WSDL and XSD map to PL/SQL: naming, type mapping, records, VARRAYs, facets validation, attributes, xs:any, exceptions."
---

# Concepts

## From WSDL to PL/SQL

| WSDL / XSD | PL/SQL |
|---|---|
| operation | function `fc_<operation>` (snake_case) |
| input part / element child | parameter `wp_<name>` |
| endpoint | last parameter `wp_url`, default taken from the WSDL address when present |
| output element | function return value |
| response with several child elements | function returns one record (`tp_rc_<response>`) with a field for each element |
| complex type | `RECORD` named `tp_rc_<type>`, fields `m_<name>` |
| element with `maxOccurs > 1` / `unbounded` | `VARRAY(100000)` named `tp_va_<type>` |
| `xs:attribute` on a complex type | field `m_attr_<name>` of the record: written into the opening tag when not `NULL`, read back from responses |
| complex type with simple content (text and attributes) | the text is field `m_value`, the attributes are `m_attr_<name>`; `<Price currency="USD">9.99</Price>` |
| `xs:group` reference | expanded in place into the enclosing record |
| `xs:choice` | all alternatives become optional parameters or fields; set the one you want, the others stay `NULL` and are not sent |
| nested `xs:sequence` / `xs:choice` | flattened into the enclosing record; optional when the group is optional or sits in a choice |
| SOAP fault | exception `err_soap_fault` plus the fault in `ex_soap_fault` |
| XML that cannot be parsed | exception `err_xml_parsing` |
| value rejected before the call | exception `err_input_validation` |

Names are converted to `snake_case` and shortened to fit Oracle's identifier length limit. The prefixes (`fc_`, `wp_`, `m_`, `tp_rc_`,
`tp_va_`) keep generated names away from most PL/SQL reserved words, but the generator does not check for collisions, so compile the
result and rename in the WSDL if a name clashes.

## Type mapping

| XSD type | PL/SQL type |
|---|---|
| `string`, `anyType` | `CLOB` |
| `ID`, `NCName`, `token`, `QName`, `language`, ... | `VARCHAR2(32767)` |
| `base64Binary` | `BLOB` |
| `date`, `dateTime`, `time` | `TIMESTAMP WITH TIME ZONE` |
| `decimal`, `double`, `float` | `NUMBER` |
| `int`, `long`, `short`, `byte`, `integer` and their relatives | `INTEGER` |
| `boolean` | `BOOLEAN` |
| anything else | not supported: generation reports `Unsupported type` |

Strings are `CLOB` so a value is never silently truncated; dates are converted with the formats `fc_to_date`, `fc_to_time` and
`fc_to_datetime` accept (with or without time zone and fraction).

### Restrictions

A simple type with facets gets an input validator: a value that breaks one raises `err_input_validation` before any request is sent.
Checked: `enumeration` (strings), `length`, `minLength`, `maxLength`, `pattern` (as `REGEXP_LIKE`, anchored as XSD requires) and
`minInclusive`/`maxInclusive`/`minExclusive`/`maxExclusive` on numeric types. Facets that cannot be checked are listed in the FAQ.

An **`xs:any`** wildcard inside a type becomes a `CLOB` field (`m_any`, `m_any2`, ...) holding raw XML: a request inserts it as it is, without a wrapping element; a response fills it with the child elements of the enclosing element that no other field claimed. Leave it `NULL` to send nothing.

`xs:list` and `xs:union` simple types are sent as text (`CLOB`): for a list, pass the items separated by spaces.

## Faults and errors

```mermaid
flowchart TD
    A[call fc_operation] --> V{enumeration valid?}
    V -- no --> E1[err_input_validation]
    V -- yes --> P[POST over UTL_HTTP]
    P --> X{response parses as XML?}
    X -- no --> E2[ORA-20001 with the HTTP status]
    X -- yes --> F{Envelope contains a Fault?}
    F -- yes --> E3[ex_soap_fault filled and err_soap_fault raised]
    F -- no --> R[map Body to the return value]
```

The fault record has `m_faultcode`, `m_faultstring` and `m_faultactor`. Catch `err_soap_fault` and read
`<package>.ex_soap_fault` to see them (the generated test script shows the pattern).

## Operations, services and packages

One run generates one package from all (or the selected) operations of the WSDL. A WSDL with several services contributes all
their operations unless you filter with [`-ws`](cli.md); a long list can be split across packages with `-p`.

## SOAP version

The client speaks **SOAP 1.2** when the WSDL declares a 1.2 binding and **SOAP 1.1** otherwise; `-s` overrides it
(see [SOAP version](cli.md#soap-version-s)). The version changes the envelope namespace, the content type, how the action is sent and
the shape of the fault record (`ex_soap_fault`): 1.1 has `m_faultcode`, `m_faultstring`, `m_faultactor`; 1.2 has `m_code`
(with `m_value` and `m_sub_code`), `m_reason` (`m_text`), `m_node` and `m_role`.

## SOAP style

Document/literal and RPC/literal bindings are supported. The generator chooses the parser by binding style, so WSDLs without a
`<types>` section (typical for RPC) work: parts are typed directly with XSD types.
