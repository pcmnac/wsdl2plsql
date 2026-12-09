# Security policy

## Reporting a vulnerability

Please report vulnerabilities privately through GitHub private vulnerability reporting:
<https://github.com/pcmnac/wsdl2plsql/security/advisories/new>

Do not open a public issue for a security problem. You will get a reply as soon as the maintainer can look at it.

## Supported versions

Only the latest commit on the default branch receives fixes. No version has been released.

## Scope notes

- The generator parses the WSDL (and any schema it imports, which may be fetched over the network) with the `soa-model-core` library. Run it only on WSDL files you trust.
- Generated PL/SQL runs in your database with your privileges. Review it before installing; see "Security notes for the generated code" in the README.
