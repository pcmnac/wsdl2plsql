#!/usr/bin/env bash
# Regenerates examples/*/generated with the jar built by `./mvnw package`.
set -euo pipefail
cd "$(dirname "$0")/.."
jar=target/wsdl2plsql.jar
[ -f "$jar" ] || { echo "build first: ./mvnw -B -ntp package" >&2; exit 1; }
gen() { # dir wsdl package
  rm -rf "examples/$1/generated"
  java -jar "$jar" -i "examples/$1/$2" -n "$3" -o "examples/$1/generated"
}
gen calculator  calculator.wsdl pk_calculator
gen calculator-soap12 calculator-soap12.wsdl pk_calculator_soap12
gen bookstore   bookstore.wsdl  pk_bookstore
gen weather-rpc weather.wsdl    pk_weather
gen contacts-asmx contacts.wsdl pk_contacts
