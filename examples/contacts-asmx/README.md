# contacts-asmx

A WSDL shaped like the ones ASP.NET (ASMX) and WCF publish, the most common kind found in companies:

- an operation with an **empty request element** (`Ping`),
- `minOccurs="0"` strings and an `ArrayOfString` / `ArrayOfContact` wrapper (generated as `VARRAY`s),
- a `nillable` `dateTime` that is required (`Nullable<DateTime>` in .NET): a `NULL` is sent as `xsi:nil="true"`, not as an empty value the server would reject,
- a `boolean`,
- **simple content**: `Salary` is text with a `currency` attribute (`<Salary currency="BRL">1234.50</Salary>`); the text is `m_value` and the attribute `m_attr_currency`,
- an **`xs:any`** wildcard at the end of `Contact`: it becomes `m_any`, a `CLOB` of raw XML (inserted as it is in a request; in a response it receives the child elements no other field claimed),
- **both** a SOAP 1.1 and a SOAP 1.2 binding for the same port type: the tool picks 1.2 (use `-s 1.1` for the other).

```bash
java -jar target/wsdl2plsql.jar -i examples/contacts-asmx/contacts.wsdl -n pk_contacts -o out
```

The generated package compiles on Oracle in CI, like the other examples.
