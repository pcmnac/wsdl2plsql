# weather-rpc

An RPC/literal service whose WSDL has no `<types>` section at all: message parts are typed
directly with XSD types (`xsd:string`, `xsd:date`, `xsd:double`, `xsd:boolean`).

```bash
java -jar target/wsdl2plsql.jar -i examples/weather-rpc/weather.wsdl -n pk_weather -o out
```

Useful to see that the generator does not need a schema, and how scalar types map:
`string` becomes `CLOB`, `date` becomes `TIMESTAMP WITH TIME ZONE`, `double` becomes `NUMBER`.
