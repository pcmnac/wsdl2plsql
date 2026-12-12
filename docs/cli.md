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
| `-d`, `--debug` | Generate the client with `dbms_output` debugging output: the body gets a helper (`fc_print_long_clob`) that prints long CLOBs, used for tracing |
| `-p`, `--operations-per-package <n>` | Split the operations into several packages of at most `n` operations |
| `-ws`, `--wsdl-services <s1,s2,...>` | Only these services |
| `-wsp <path>` | Same, read from a `.properties` file, one service per line |
| `-wo`, `--wsdl-operations <o1,o2,...>` | Only these operations |
| `-wop <path>` | Same, read from a file, one operation per line |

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

A WSDL that cannot be parsed, or a construct the generator does not support, stops generation and the error is printed. Today the
command prints the stack trace and still exits with status 0, so a script should check that the expected files exist (or capture the
output) rather than rely on the exit code. See the [limitations](faq.md#limitations).
