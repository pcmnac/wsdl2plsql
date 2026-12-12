---
name: wsdl2plsql
description: Generate an Oracle PL/SQL client (package spec, body and test script) for a SOAP 1.1 or 1.2 service from its WSDL with wsdl2plsql. Use when asked to call a SOAP web service from Oracle PL/SQL, to regenerate such a package, or to explain what the generated code does and does not do.
---

# wsdl2plsql

A Java 21 command-line tool: WSDL in, a PL/SQL package out. The generated code uses only built-in Oracle packages (`UTL_HTTP`, `XMLTYPE`, `DBMS_XMLGEN`, ...); nothing to install in the database.

```bash
java -jar wsdl2plsql.jar -i service.wsdl -n pk_service -o out
```

Download `wsdl2plsql.jar` from the [latest release](https://github.com/pcmnac/wsdl2plsql/releases/latest). It writes the package specification, the body and a test script into `out/`.

## Options that matter

- `-i` WSDL path or URL, `-n` package name, `-o` output directory (all three in every call).
- `-s 1.1|1.2|auto`: SOAP version. `auto` follows the WSDL bindings (1.2 wins when both exist). Asking for a version the WSDL lacks is an error, not a silent fallback.
- `-l` (lenient): skip, with a warning, schema constructs that cannot be generated, instead of stopping. Without it the error names the construct.
- `-p <n>` splits big WSDLs into several packages; `-ws`/`-wo` (or `-wsp`/`-wop` files) keep only some services or operations.

## Rules that are easy to get wrong

- **Never edit the generated package by hand**; change the WSDL or the options and regenerate. Output is deterministic.
- **HTTPS needs an Oracle wallet**: call `pk_x.pr_set_wallet('file:/path/to/wallet', password)` once per session before the first `https://` call. Keep the password out of source code.
- **Not supported:** WS-Security, MTOM/SwA attachments, `rpc/encoded` bindings, messages with several body parts. What exists is HTTP Basic authentication, extra HTTP headers and TLS through a wallet.
- Some facets (whiteSpace, date ranges, some regex constructs) are left to the server; the generator warns for each.
- Verified on Oracle Database Free 23ai only. Compile the output in your environment.

## Where to read more

[Documentation](https://pcmnac.github.io/wsdl2plsql/) (`llms-full.txt` there has every page in one file), especially Command line, Generated code and Security.
