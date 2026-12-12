# contacts-asmx

A WSDL shaped like the ones ASP.NET (ASMX) and WCF publish, the most common kind found in companies:

- an operation with an **empty request element** (`Ping`),
- `minOccurs="0"` strings and an `ArrayOfString` / `ArrayOfContact` wrapper (generated as `VARRAY`s),
- a `dateTime` and a `boolean`,
- **both** a SOAP 1.1 and a SOAP 1.2 binding for the same port type: the tool picks 1.2 (use `-s 1.1` for the other).

```bash
java -jar target/wsdl2plsql.jar -i examples/contacts-asmx/contacts.wsdl -n pk_contacts -o out
```

The generated package compiles on Oracle in CI, like the other examples.
