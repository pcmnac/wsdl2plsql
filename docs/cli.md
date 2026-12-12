---
description: "Every command-line option: input, package name, output, SOAP version, lenient mode, splitting big WSDLs, filtering services and operations."
---

# Command line

```text
java -jar wsdl2plsql.jar -i <wsdl> -n <package> -o <dir> [options]
```

`-h` prints the option list.

## Options

| Option | Meaning |
|---|---|
| `-i`, `--wsdl-input <src>` | WSDL location: a local path or a URL. Imported schemas are resolved relative to it |
| `-n`, `--package-name <name>` | Name of the generated PL/SQL package |
| `-o`, `--output-dir <path>` | Directory for the generated files; created if missing |
| `-s`, `--soap-version <1.1\|1.2\|auto>` | SOAP version of the generated client (see below). Default `auto` |
| `-l`, `--lenient` | Skip, with a warning, schema constructs that cannot be generated (see [Unsupported constructs](#unsupported-constructs-l)) instead of failing |
| `-d`, `--debug` | Generate the client with `dbms_output` debugging output: the body gets a helper (`fc_print_long_clob`) that prints long CLOBs, used for tracing |
| `-p`, `--operations-per-package <n>` | Split the operations into several packages of at most `n` operations |
| `-ws`, `--wsdl-services <s1,s2,...>` | Only these services |
| `-wsp <path>` | Same, read from a `.properties` file, one service per line |
| `-wo`, `--wsdl-operations <o1,o2,...>` | Only these operations |
| `-wop <path>` | Same, read from a file, one operation per line |

## SOAP version: `-s`

By default (`auto`) the version follows the bindings declared in the WSDL: **SOAP 1.2** when there is a `soap12` binding, otherwise
SOAP 1.1. When a WSDL declares both, 1.2 wins unless you ask for 1.1:

```bash
java -jar wsdl2plsql.jar -i service.wsdl -n pk_service -o out -s 1.1
```

Asking for a version the WSDL has no binding for stops with an error (`The WSDL has no SOAP 1.2 binding (found: [SOAP 1.1])`)
instead of silently generating the other version. Only the ports of the chosen version are generated.

| | SOAP 1.1 | SOAP 1.2 |
|---|---|---|
| Envelope namespace | `http://schemas.xmlsoap.org/soap/envelope/` | `http://www.w3.org/2003/05/soap-envelope` |
| `Content-Type` | `text/xml` | `application/soap+xml; charset=utf-8; action="..."` |
| Action | `SOAPAction: "..."` header | `action` parameter of the media type |
| Fault | `faultcode`, `faultstring`, `faultactor` | `Code/Value`, `Code/SubCode`, `Reason/Text`, `Node`, `Role` |

## Unsupported constructs: `-l`

Some schema constructs have no PL/SQL representation yet: an `xs:any` directly in a response message, `xs:group` references, simple content
(text with attributes) and repeating groups. By default the generator **stops with an error that names the construct**, because
generating anyway would produce a request that silently lacks it:

```text
Generation failed: complex type (anonymous) contains an xs:any wildcard. Fix the WSDL, or use --lenient to generate without it (the request will lack it).
```

`-l` generates anyway, logs one warning per skipped construct, and leaves it out of the request and the response mapping. Use it only
when you know the server does not need what is skipped.

## Big WSDLs: `-p`

PL/SQL packages have a program size limit, and large services can exceed it. With `-p 20` a service with 50 operations becomes
three packages named `pk_service_part1` ... `pk_service_part3` (numbers are zero-padded when there are many parts), each with its
own `_spc.sql`, `.sql` and `_test.sql`.

```bash
java -jar wsdl2plsql.jar -i big.wsdl -n pk_big -o out -p 20
```

## Only part of a service: `-ws` and `-wo`

```bash
# two operations only
java -jar wsdl2plsql.jar -i service.wsdl -n pk_part -o out -wo GetBook,SearchBooks

# the same list kept in a file under version control
printf 'GetBook\nSearchBooks\n' > ops.properties
java -jar wsdl2plsql.jar -i service.wsdl -n pk_part -o out -wop ops.properties
```

Types that no selected operation uses are not emitted.

## Output files

For a package named `pk_x` the files are `PK_X_spc.sql`, `PK_X.sql` and `PK_X_test.sql` (upper-case names). Existing files are
overwritten.

## Exit status and errors

A WSDL that cannot be parsed, or a construct the generator does not support, stops generation: the error is logged and the command
exits with status 1, so a script or CI job can rely on it. See the [limitations](faq.md#limitations).
