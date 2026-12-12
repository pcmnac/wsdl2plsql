---
description: "What the generated client does and does not do about authentication, TLS, ACLs and input validation, and the supply-chain controls of the project."
---

# Security

The generated package is a starting point, not a hardened client. This page says what it does and what you must provide.

## What the generated code does

- **Escapes values.** String values are escaped with `dbms_xmlgen.convert(..., dbms_xmlgen.entity_encode)` before they go into the
  SOAP envelope, and values read from the response are decoded the same way. Other types are converted with type masks (numbers,
  dates), so user input cannot add XML elements.
- **Builds XML, not SQL.** There is no dynamic SQL in the generated code, so nothing to bind. When you call the functions, pass your
  own values as bind variables or parameters; never concatenate user input into a SQL string.

## What you must provide

- **HTTPS needs a wallet.** Call `pk_x.pr_set_wallet('file:/path/to/wallet', wallet_password)` once in the session before the first
  call to an `https://` service, and keep the wallet password out of source code. Plain `http://` is unencrypted.
- **Authentication.** Nothing is stored in the generated code. For HTTP Basic call `pk_x.pr_set_basic_auth(user, password)` with a
  secret read from a protected store, and for API keys or tokens `pk_x.pr_set_header('X-Api-Key', value)`; `pk_x.pr_clear_headers`
  forgets both. The settings live in package state, so they apply to every call of the session: clear them when you are done. Do
  not paste secrets into the WSDL or the generated files.
- **Network access control.** `wp_url` is a function parameter. If your application lets users choose it, they choose where the
  database connects. Keep it fixed or validate it, and restrict reachable hosts with the Oracle network ACL
  (`DBMS_NETWORK_ACL_ADMIN`).

## Trust the WSDL

The element names in the generated code come from the WSDL, and the generator parses the WSDL and every schema it imports, possibly
over the network. Run it only on WSDL files you trust, and review the generated code before installing it.

## Supply chain of the tool

- Every dependency and Maven plugin has an exact version; `maven-enforcer-plugin` bans dynamic versions and requires dependency
  convergence. The Maven wrapper pins Maven and the wrapper jar by SHA-256.
- GitHub Actions are pinned by commit SHA; CI has read-only permissions, CodeQL runs weekly and on pull requests, and pull
  requests get a dependency review. Dependabot proposes weekly updates.
- No third-party binaries are committed.

Report vulnerabilities as described in [SECURITY.md](https://github.com/pcmnac/wsdl2plsql/blob/main/SECURITY.md).
