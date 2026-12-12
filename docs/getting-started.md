---
description: "Build or download the jar, generate a package from a WSDL, install it in Oracle, grant the network ACL and make the first call."
---

# Getting started

## 1. Requirements

- **JDK 21 or newer** on the machine that runs the generator.
- An **Oracle database** to run the result, with the `UTL_HTTP` package and a network ACL that lets the schema reach the service
  host. Nothing else is installed in the database.

## 2. Build the tool

```bash
git clone https://github.com/pcmnac/wsdl2plsql.git
cd wsdl2plsql
./mvnw -B -ntp package
```

The Maven wrapper downloads Maven and verifies it by SHA-256, so there is nothing else to install. The executable jar is
`target/wsdl2plsql.jar`. (`./mvnw verify` also runs the tests, Spotless and SpotBugs.)

## 3. Generate a package

Use one of the [examples](examples.md) to try it without a service:

```bash
java -jar target/wsdl2plsql.jar \
  -i examples/calculator/calculator.wsdl \
  -n pk_calculator \
  -o out
```

You get three files in `out/`:

```text
PK_CALCULATOR_spc.sql   specification
PK_CALCULATOR.sql       body
PK_CALCULATOR_test.sql  test skeleton
```

`-i` also accepts a URL, so `-i https://host/service?wsdl` works for a live service.

## 4. Allow the database to reach the service

`UTL_HTTP` is subject to the Oracle network ACL. As a DBA, allow your schema to connect to the service host (Oracle 11g and later):

```sql
BEGIN
  DBMS_NETWORK_ACL_ADMIN.APPEND_HOST_ACE(
    host => 'example.com',
    ace  => xs$ace_type(privilege_list => xs$name_list('connect'),
                        principal_name => 'MY_SCHEMA',
                        principal_type => xs_acl.ptype_db));
END;
/
```

For an `https://` service you also need an Oracle wallet with the service's certificate, set in the session with
`UTL_HTTP.SET_WALLET` before the call. See [Security](security.md).

## 5. Compile and call

```sql
@out/PK_CALCULATOR_spc.sql
@out/PK_CALCULATOR.sql
```

Then call a function (the last parameter is the endpoint, which defaults to the address in the WSDL when it has one):

```sql
SELECT pk_calculator.fc_add(2, 3, 'https://example.com/calc') FROM dual;
```

or run the generated skeleton to see the result and the network time:

```sql
SET SERVEROUTPUT ON
@out/PK_CALCULATOR_test.sql
```

## Next

[Command line options](cli.md), or how [types are mapped](concepts.md).

## Docker

From the first release the generator is also a container image (no JDK needed):

```bash
docker run --rm -v "$PWD":/work ghcr.io/pcmnac/wsdl2plsql -i service.wsdl -n pk_service -o out
```

The image is built from the release jar by the release workflow, runs as a non-root user and carries a provenance attestation.
