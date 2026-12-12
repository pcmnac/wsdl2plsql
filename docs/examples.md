---
description: "The example WSDLs (calculator, SOAP 1.2, bookstore, weather RPC, ASMX-style contacts) with their generated PL/SQL."
---

# Examples

Three WSDLs in [`examples/`](https://github.com/pcmnac/wsdl2plsql/tree/main/examples), each with the PL/SQL generated from it
committed under `generated/`. A test regenerates them on every build, so the output you read here is what the tool produces today.

| Example | Style | What it shows |
|---|---|---|
| [calculator](https://github.com/pcmnac/wsdl2plsql/tree/main/examples/calculator) | document/literal | One operation, two integers in, one number out |
| [calculator-soap12](https://github.com/pcmnac/wsdl2plsql/tree/main/examples/calculator-soap12) | document/literal, SOAP 1.2 | The calculator with a `soap12` binding: 2003 envelope, `application/soap+xml`, 1.2 fault |
| [bookstore](https://github.com/pcmnac/wsdl2plsql/tree/main/examples/bookstore) | document/literal | Records, `VARRAY`s, dates, booleans, binary data, three operations |
| [contacts-asmx](https://github.com/pcmnac/wsdl2plsql/tree/main/examples/contacts-asmx) | document/literal, SOAP 1.1 + 1.2 | The shape ASP.NET/WCF services publish: empty request element, `ArrayOf…` wrappers, both bindings |
| [weather-rpc](https://github.com/pcmnac/wsdl2plsql/tree/main/examples/weather-rpc) | RPC/literal | No `<types>` section: parts typed directly with XSD types |

```bash
java -jar target/wsdl2plsql.jar -i examples/bookstore/bookstore.wsdl -n pk_bookstore -o out
```

## Bookstore: how a type travels

The XSD:

```xml
<xs:complexType name="Book">
  <xs:sequence>
    <xs:element name="isbn" type="tns:Isbn"/>
    <xs:element name="title" type="xs:string"/>
    <xs:element name="author" type="xs:string" maxOccurs="unbounded"/>
    <xs:element name="price" type="xs:decimal"/>
    <xs:element name="published" type="xs:date"/>
    <xs:element name="inStock" type="xs:boolean"/>
    <xs:element name="cover" type="xs:base64Binary" minOccurs="0"/>
  </xs:sequence>
</xs:complexType>
```

becomes, in `PK_BOOKSTORE_spc.sql`:

```sql
TYPE tp_va_string IS VARRAY(100000) OF CLOB;

TYPE tp_rc_book IS RECORD (
    m_isbn CLOB,
    m_title CLOB,
    m_author tp_va_string,
    m_price NUMBER,
    m_published TIMESTAMP WITH TIME ZONE,
    m_in_stock BOOLEAN,
    m_cover BLOB
);

TYPE tp_va_book IS VARRAY(100000) OF tp_rc_book;
```

and an operation that returns a list of books is a function returning `tp_va_book`.

## Calling it

```sql
DECLARE
  wl_books pk_bookstore.tp_va_book;
BEGIN
  wl_books := pk_bookstore.fc_search_books(wp_query => 'sql', wp_max_results => 10);
  FOR i IN 1 .. wl_books.COUNT LOOP
    dbms_output.put_line(wl_books(i).m_title);
  END LOOP;
END;
/
```

The parameter names follow the WSDL (`wp_query`, `wp_max_results`); `wp_url` defaults to the address in the WSDL.
