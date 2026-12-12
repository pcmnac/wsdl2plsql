# calculator

The smallest useful WSDL: one `Add` operation, document/literal, two `int` in, one `long` out.

```bash
java -jar target/wsdl2plsql.jar -i examples/calculator/calculator.wsdl -n pk_calculator -o out
```

The generated call (see [generated/PK_CALCULATOR_spc.sql](generated/PK_CALCULATOR_spc.sql)):

```sql
FUNCTION fc_add (wp_a IN INTEGER, wp_b IN INTEGER, wp_url VARCHAR2 DEFAULT '...') RETURN INTEGER;
```

Every operation becomes a function named `fc_<operation>`, its parameters are prefixed `wp_`, and
the last one is always the endpoint URL so one package can talk to several environments.
