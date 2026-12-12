# bookstore

A richer document/literal service: `GetBook`, `SearchBooks` and `PlaceOrder`.

It exercises most of the type mapping:

- a record (`Book`) with a repeating element (`author`, unbounded) that becomes a `VARRAY`
- a simple type with a facet (`Isbn`, max length 13) and an enumeration (`Shipping`), which the generated code validates before sending
- `decimal`, `date`, `boolean` and optional `base64Binary` fields
- a nested record in a request (`OrderLine`)
- XML attributes (`Book/@id`, `Book/@rating`, `OrderLine/@gift`), which become fields named `m_attr_<name>`: written into the opening tag
  when not `NULL`, and read back from responses

```bash
java -jar target/wsdl2plsql.jar -i examples/bookstore/bookstore.wsdl -n pk_bookstore -o out
```

Look at `tp_rc_book` and `tp_va_*` in [generated/PK_BOOKSTORE_spc.sql](generated/PK_BOOKSTORE_spc.sql)
and at the generated test script, which builds a record and calls each function.

`PlaceOrder` answers with several elements (`orderId`, `total`, `estimatedDelivery`), so `fc_place_order` returns a record,
`tp_rc_place_order_response`, with one field for each.
