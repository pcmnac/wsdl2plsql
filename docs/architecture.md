---
description: "How the generator works: parse the WSDL, build an intermediate model, write the package spec, body and test script."
---

# Architecture

wsdl2plsql is a single Java program with a classic compiler shape: **parse, build an intermediate model, write**.

![The generation pipeline](images/pipeline.svg)

## Pipeline

```mermaid
flowchart LR
    W[(WSDL + imported XSD)] --> D[predic8 soa-model-core<br/>Definitions]
    D --> C[Context]
    C --> TP[TypesParser]
    C --> OP[OperationsParser]
    TP -->|records, varrays,<br/>exceptions| M[(Model in Context)]
    OP -->|functions,<br/>parameters| M
    M --> SW[SpecWriter]
    M --> FW[FunctionBodyWriter]
    M --> TW[TestsWriter]
    SW --> S1[PK_X_spc.sql]
    FW --> S2[PK_X.sql]
    TW --> S3[PK_X_test.sql]
    FW -.-> UF[util-functions.txt.mustache]
```

1. **Parse.** `wsdl2plsql.run()` loads the WSDL (and every schema it imports) with predic8's `soa-model-core` into a `Definitions`
   object, and creates a `Context`.
2. **Types.** `TypesParser` walks the schemas: simple types become validators or scalar mappings, complex types become `RecordType`,
   repeated elements become `VarrayType`, and the default exceptions (SOAP fault, XML parsing, input validation) are registered once.
3. **Operations.** `OperationsParser` delegates to `DocumentStyleOperationParser` or `RpcStyleOperationParser` depending on the binding
   and produces a `Function` per operation, with its `Parameter`s, return type and faults.
4. **Select.** The operations chosen by `-wo`/`-ws`/`-p` are marked eligible; only the types and exceptions they use are emitted.
5. **Write.** Three writers read the model and produce the files. Fixed helper code (HTTP post, date and base64 conversion) comes
   from a Mustache template; the rest is assembled by the writers.

## The model

```mermaid
classDiagram
    class Context {
        packageName
        protocol
        customTypes
        exceptions
        plFunctions
        isElegible(x)
    }
    class Type {
        <<abstract>>
        decl()
        forwardDecl()
    }
    class RecordType
    class VarrayType
    class Function { decl() doc() }
    class Parameter
    class Exception
    class ITypeDef {
        <<interface>>
    }
    Context o-- Type
    Context o-- Function
    Context o-- Exception
    Type <|-- RecordType
    Type <|-- VarrayType
    Function o-- Parameter
    Parameter --> ITypeDef
    RecordType --> ITypeDef : fields
    ITypeDef <|.. XsdTypeDef
    ITypeDef <|.. SimpleTypeDef
    ITypeDef <|.. ComplexTypeDef
    ITypeDef <|.. ArrayTypeDef
```

`ITypeDef` is the bridge from an XSD type to its PL/SQL spelling: `XsdTypeDef` for the built-in XSD types, `SimpleTypeDef` for
restrictions (with an `InputValidator` built from the facets), `ComplexTypeDef` for records and `ArrayTypeDef` for repeated elements.

## Naming and reserved words

Two small strategies are plugged into the `Context`:

- `KeywordEmitter` (`DefaultKeywordEmitter`): the PL/SQL keywords used in the output (`CREATE OR REPLACE`, `PRAGMA`, ...), kept in one
  place.
- `SymbolNameEmitter` (`DefaultSymbolNameEmitter`): turns XML names into snake_case, length-limited PL/SQL identifiers with the `tp_rc_`, `tp_va_`, `m_`, `fc_` and `wp_` prefixes.

## Quality gates

The generated PL/SQL is **compiled and executed in Oracle Database Free** by `scripts/oracle-it.sh` (CI workflow `oracle`): every example
is compiled with no errors, and the calculator clients, SOAP 1.1 and 1.2, call a strict mock SOAP server. Its first run found two
generator bugs that text comparison had missed.

The output is also protected by a **golden-file test** (`GeneratorGoldenTest`) and by `ExamplesTest`, which regenerates every folder under
`examples/` and compares it with the committed output. A change in generated code is therefore always visible in a diff. Build rules
(exact versions, Spotless, SpotBugs, CodeQL) are recorded as [decisions](adr/README.md).
