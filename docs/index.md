---
description: "What wsdl2plsql is: a Java command-line tool that turns a WSDL into an Oracle PL/SQL package that calls the SOAP service with UTL_HTTP."
---

# wsdl2plsql

![wsdl2plsql: WSDL in, Oracle PL/SQL package out](images/hero.svg)

**wsdl2plsql** reads a WSDL and writes an Oracle **PL/SQL client** for the SOAP service it describes: a package with one typed
function per operation, ready to call from SQL*Plus, a job or your own PL/SQL. The generated code talks to the service with
`UTL_HTTP`, so the database needs nothing installed besides a network ACL.

```bash
java -jar wsdl2plsql.jar -i https://example.com/service?wsdl -n pk_service -o out
```

```sql
-- out/PK_SERVICE.sql and out/PK_SERVICE_spc.sql, compiled in your schema:
DECLARE
  wl_sum INTEGER;
BEGIN
  wl_sum := pk_calculator.fc_add(wp_a => 2, wp_b => 3, wp_url => 'https://example.com/calc');
  dbms_output.put_line(wl_sum);   -- 5
EXCEPTION
  WHEN pk_calculator.err_soap_fault THEN
    dbms_output.put_line(pk_calculator.ex_soap_fault.m_faultstring);
END;
/
```

## What you get from one WSDL

| File | Content |
|---|---|
| `PK_X_spc.sql` | Package specification: PL/SQL records and collections for the XSD types, exceptions, one documented function signature per operation |
| `PK_X.sql` | Package body: builds the SOAP envelope, calls the service, parses the response, raises faults as PL/SQL exceptions |
| `PK_X_test.sql` | An anonymous block that calls every operation and prints the result and the network time |

![The generation pipeline](images/pipeline.svg)

## Why it exists

Integrating an Oracle database with a SOAP service by hand means writing and maintaining XML strings, `XMLTYPE` extractions and
type conversions for every operation. This tool derives all of that from the contract, so a changed WSDL is a regeneration, not a
rewrite.

!!! note "Status"
    A small, maintained command-line tool. It covers document/literal and RPC/literal services with common XSD types. The
    [limitations](faq.md#limitations) list what it does not do, and the generated code has not been compiled against every Oracle
    version: see the [FAQ](faq.md).

## Where to go next

- [Getting started](getting-started.md): build the tool, generate a package, run it in Oracle.
- [Command line](cli.md): every option, splitting big WSDLs, filtering services and operations.
- [Concepts](concepts.md): how XSD types, operations and faults become PL/SQL.
- [Architecture](architecture.md): how the generator is built, with diagrams.
- [Generated code](generated-code.md): a guided tour of what a generated package does at run time.
- [Examples](examples.md): three WSDLs with their output.
- [Security](security.md): what the generated code does and what you must add.
