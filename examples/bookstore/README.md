# bookstore

A richer document/literal service: `GetBook`, `SearchBooks` and `PlaceOrder`.

It exercises most of the type mapping:

- a record (`Book`) with a repeating element (`author`, unbounded) that becomes a `VARRAY`
- a simple type with a facet (`Isbn`, max length 13) and an enumeration (`Shipping`), which the generated code validates before sending
- `decimal`, `date`, `boolean` and optional `base64Binary` fields
- a nested record in a request (`OrderLine`)

```bash
java -jar target/wsdl2plsql.jar -i examples/bookstore/bookstore.wsdl -n pk_bookstore -o out
```

Look at `tp_rc_book` and `tp_va_*` in [generated/PK_BOOKSTORE_spc.sql](generated/PK_BOOKSTORE_spc.sql)
and at the generated test script, which builds a record and calls each function.

Operations return a single element: a response with several sibling elements is not supported yet
(see the limitations in the main README).
