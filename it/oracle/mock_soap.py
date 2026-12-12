#!/usr/bin/env python3
"""A tiny SOAP calculator used by the Oracle integration test.

It answers the `Add` operation of examples/calculator (SOAP 1.1) and examples/calculator-soap12
(SOAP 1.2) on the same URL, choosing the version from the request's Content-Type, and it is strict
about what a real server would check: the envelope namespace must match the media type, SOAP 1.1
needs a SOAPAction header and SOAP 1.2 carries the action in the media type. A request with a = -1
is answered with a SOAP fault in the matching version.
"""
import re
import sys
from http.server import BaseHTTPRequestHandler, HTTPServer

NS11 = "http://schemas.xmlsoap.org/soap/envelope/"
NS12 = "http://www.w3.org/2003/05/soap-envelope"
TNS = "urn:example:calculator"


def envelope(ns, body):
    return (
        f'<?xml version="1.0" encoding="UTF-8"?><soapenv:Envelope xmlns:soapenv="{ns}">'
        f"<soapenv:Body>{body}</soapenv:Body></soapenv:Envelope>"
    )


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def log_message(self, fmt, *args):
        sys.stderr.write("mock-soap: " + (fmt % args) + "\n")

    def reply(self, status, content_type, payload):
        data = payload.encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length)
        text = raw.decode("utf-8")
        ctype = self.headers.get("Content-Type", "")
        sys.stderr.write(f"mock-soap: Content-Type={ctype!r} SOAPAction={self.headers.get('SOAPAction')!r}\n")
        sys.stderr.write(f"mock-soap: body={text}\n")

        if ctype.startswith("application/soap+xml"):
            ns, version = NS12, "1.2"
            if 'action="urn:example:calculator/Add"' not in ctype:
                return self.reply(400, "text/plain", "SOAP 1.2 action missing from Content-Type")
        elif ctype.startswith("text/xml"):
            ns, version = NS11, "1.1"
            if self.headers.get("SOAPAction") != '"urn:example:calculator/Add"':
                return self.reply(400, "text/plain", "SOAP 1.1 needs a quoted SOAPAction header")
        else:
            return self.reply(415, "text/plain", f"unsupported media type {ctype}")

        if f'="{ns}"' not in text:
            return self.reply(400, "text/plain", f"envelope is not in the SOAP {version} namespace")

        a = re.search(r"<tns:a>(-?\d+)</tns:a>", text)
        b = re.search(r"<tns:b>(-?\d+)</tns:b>", text)
        if not a or not b:
            return self.reply(400, "text/plain", "a and b are required")
        a, b = int(a.group(1)), int(b.group(1))

        ctype_out = "application/soap+xml; charset=utf-8" if version == "1.2" else "text/xml; charset=utf-8"
        if a == -1:
            if version == "1.2":
                fault = (
                    "<soapenv:Fault><soapenv:Code><soapenv:Value>soapenv:Receiver</soapenv:Value></soapenv:Code>"
                    '<soapenv:Reason><soapenv:Text xml:lang="en">boom</soapenv:Text></soapenv:Reason></soapenv:Fault>'
                )
            else:
                fault = "<soapenv:Fault><faultcode>soapenv:Server</faultcode><faultstring>boom</faultstring></soapenv:Fault>"
            return self.reply(500, ctype_out, envelope(ns, fault))

        result = f'<tns:AddResult xmlns:tns="{TNS}"><tns:sum>{a + b}</tns:sum></tns:AddResult>'
        return self.reply(200, ctype_out, envelope(ns, result))


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8080
    HTTPServer(("0.0.0.0", port), Handler).serve_forever()
