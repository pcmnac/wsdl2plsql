---
description: "A guided tour of the generated package: call flow, configuration procedures (timeout, auth, wallet, headers), fault and error handling."
---

# Generated code

A guided tour of what a package does, using the [calculator example](examples.md) (`pk_calculator`).

## Specification

```sql
CREATE OR REPLACE PACKAGE pk_calculator AS
    -- EXCEPTIONS
    err_xml_parsing EXCEPTION;
    err_soap_fault EXCEPTION;
    ex_soap_fault tp_rc_fault;      -- filled before err_soap_fault is raised
    err_input_validation EXCEPTION;

    -- FUNCTIONS
    FUNCTION fc_add (wp_a IN INTEGER, wp_b IN INTEGER, wp_url VARCHAR2 ...) RETURN INTEGER;
END pk_calculator;
```

Each function is preceded by a doc comment with the WSDL qualified name, the parameters and the exceptions it can raise.

## What a call does

```mermaid
sequenceDiagram
    participant U as Your PL/SQL
    participant F as fc_add
    participant H as pr_post (UTL_HTTP)
    participant S as SOAP service
    U->>F: fc_add(2, 3, url)
    F->>F: validate facets (enumeration, length, pattern, range)
    F->>F: build the SOAP envelope (escaped values)
    F->>H: pr_post(url, request, soapAction)
    H->>S: POST (text/xml or application/soap+xml)
    S-->>H: status + body
    H-->>F: wl_response_status, wl_response_text
    F->>F: XMLTYPE.createXml(response)
    alt Envelope has a Fault
        F->>F: fill ex_soap_fault
        F-->>U: raise err_soap_fault
    else success
        F->>F: extract values with XPath and convert types
        F-->>U: return value
    end
```

## The pieces in the body

| Piece | Purpose |
|---|---|
| `pr_post` | Sends the request with `UTL_HTTP` in 4000-character chunks and reads the response into a temporary CLOB |
| `fc_to_date`, `fc_to_time`, `fc_to_datetime` | Parse XSD date and time text into `TIMESTAMP WITH TIME ZONE` |
| `encode_base64`, `decode_base64` | Convert `BLOB` to and from the base64 text used in XML |
| `fc_<operation>` | Build the envelope, call `pr_post`, handle faults, extract and convert the result |

These helpers are generated into every package, so a package has no dependency on another one and can be installed on its own.

## Client configuration

Each package declares a few procedures that configure the HTTP client for the session; none of them changes the function signatures.

| Procedure | Effect |
|---|---|
| `pr_set_timeout(seconds)` | How long to wait for the server (default 60). A timeout raises `ORA-29273` (HTTP request failed) |
| `pr_set_basic_auth(user, password)` | HTTP Basic authentication for the following calls |
| `pr_set_wallet(path, password)` | Oracle wallet for `https://` (`UTL_HTTP.SET_WALLET`) |
| `pr_set_header(name, value)` | An extra header on every call, such as an API key |
| `pr_clear_headers` | Forgets the extra headers and the Basic credentials |

```sql
BEGIN
  pk_service.pr_set_timeout(30);
  pk_service.pr_set_header('X-Api-Key', 'secret-from-a-vault');
  ... pk_service.fc_operation(...) ...
  pk_service.pr_clear_headers;
END;
/
```

The request body is sent as UTF-8 and `Content-Length` counts bytes, so non-ASCII text arrives intact. An HTTP answer outside 2xx
that is not a SOAP fault raises `ORA-20001` with the status; the connection is always released, even when the call fails.

## The generated test

`PK_X_test.sql` declares one block per operation with placeholder values, calls the function and prints the result and the network
time. It also shows the exception handling for `err_soap_fault` and `err_input_validation`. Treat it as a skeleton: fill the inputs
with real data.

## Debug mode

`-d` adds `fc_print_long_clob` to the body, which prints a CLOB of any size through `dbms_output` (the normal `put_line` limit is
short). Use it to trace requests and responses while integrating.
