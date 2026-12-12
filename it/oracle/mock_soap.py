#!/usr/bin/env python3
"""A tiny SOAP server used by the Oracle integration test.

It answers the `Add` operation of examples/calculator (SOAP 1.1) and examples/calculator-soap12
(SOAP 1.2) on the same URL, choosing the version from the request's Content-Type, and the
`PlaceOrder` operation of examples/bookstore (SOAP 1.1, a response with several elements). It is strict
about what a real server would check: the envelope namespace must match the media type, SOAP 1.1
needs a SOAPAction header and SOAP 1.2 carries the action in the media type. A request with a = -1
is answered with a SOAP fault in the matching version.
"""
import base64
import re
import sys
import time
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
    timeout = 10  # a request whose Content-Length is wrong must not hang the server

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
            m = re.search(r'action="([^"]*)"', ctype)
            action = m.group(1) if m else None
        elif ctype.startswith("text/xml"):
            ns, version = NS11, "1.1"
            raw_action = self.headers.get("SOAPAction")
            if raw_action is None or not (raw_action.startswith('"') and raw_action.endswith('"')):
                return self.reply(400, "text/plain", "SOAP 1.1 needs a quoted SOAPAction header")
            action = raw_action[1:-1]
        else:
            return self.reply(415, "text/plain", f"unsupported media type {ctype}")

        if f'="{ns}"' not in text:
            return self.reply(400, "text/plain", f"envelope is not in the SOAP {version} namespace")

        ctype_out = "application/soap+xml; charset=utf-8" if version == "1.2" else "text/xml; charset=utf-8"

        if action == "urn:example:bookstore/GetBook":
            result = (
                '<tns:GetBookResult xmlns:tns="urn:example:bookstore">'
                '<tns:book id="bk-7" rating="5">'
                "<tns:isbn>9780131103627</tns:isbn><tns:title>The C Programming Language</tns:title>"
                "<tns:author>Kernighan</tns:author><tns:author>Ritchie</tns:author>"
                "<tns:price>12.5</tns:price><tns:published>1988-04-01</tns:published><tns:inStock>true</tns:inStock>"
                "</tns:book></tns:GetBookResult>"
            )
            return self.reply(200, ctype_out, envelope(ns, result))
        if action == "http://contacts.example.com/GetContacts":
            result = (
                '<tns:GetContactsResponse xmlns:tns="http://contacts.example.com/"><tns:GetContactsResult>'
                "<tns:Contact><tns:Id>7</tns:Id><tns:Name>Ana</tns:Name>"
                '<tns:Salary currency="BRL">1234.5</tns:Salary>'
                "<tns:Birthday>1990-05-17T00:00:00Z</tns:Birthday>"
                '<ext:vip xmlns:ext="urn:ext" level="gold">yes</ext:vip></tns:Contact>'
                "</tns:GetContactsResult></tns:GetContactsResponse>"
            )
            return self.reply(200, ctype_out, envelope(ns, result))
        if action == "http://contacts.example.com/SaveContact":
            # the xs:any content must arrive as XML, not as escaped text
            if '<ext:vip xmlns:ext="urn:ext">yes</ext:vip>' not in text:
                return self.reply(400, "text/plain", "xs:any content missing or escaped")
            # simple content: the text and the attribute of one element
            if '<tns:Salary currency="BRL">1234.50</tns:Salary>' not in text:
                return self.reply(400, "text/plain", "simple content (Salary) missing or malformed")
            if "<tns:Name>NoBirthday</tns:Name>" in text and 'xsi:nil="true"' not in text:
                return self.reply(400, "text/plain", "a null nillable element must be sent as xsi:nil")
            result = (
                '<tns:SaveContactResponse xmlns:tns="http://contacts.example.com/">'
                "<tns:SaveContactResult>true</tns:SaveContactResult></tns:SaveContactResponse>"
            )
            return self.reply(200, ctype_out, envelope(ns, result))
        if action == "urn:example:bookstore/PlaceOrder":
            customer = re.search(r"<tns:customer>(.*?)</tns:customer>", text)
            shipping = re.search(r"<tns:shipping>(.*?)</tns:shipping>", text)
            lines = re.findall(r"<tns:line[ >].*?</tns:line>", text)
            if not customer or not shipping or len(lines) != 2:
                return self.reply(400, "text/plain", "customer, shipping and two lines are required")
            who = customer.group(1)
            if who == "needs-auth":
                expected = "Basic " + base64.b64encode(b"svc:s3cret").decode()
                if self.headers.get("Authorization") != expected:
                    return self.reply(401, "text/plain", "credentials required")
            if who == "needs-key" and self.headers.get("X-Api-Key") != "k-123":
                return self.reply(403, "text/plain", "api key required")
            if who == "unavailable":
                return self.reply(503, ctype_out, envelope(ns, ""))
            if who == "slow":
                time.sleep(3)
            if not lines[0].startswith('<tns:line gift="true">') or lines[1].startswith("<tns:line "):
                return self.reply(400, "text/plain", "gift attribute expected on the first line only")
            result = (
                '<tns:PlaceOrderResult xmlns:tns="urn:example:bookstore">'
                f"<tns:orderId>ORD-{customer.group(1)}-{shipping.group(1)}</tns:orderId>"
                "<tns:total>30.50</tns:total><tns:estimatedDelivery>2026-12-24</tns:estimatedDelivery>"
                "</tns:PlaceOrderResult>"
            )
            return self.reply(200, ctype_out, envelope(ns, result))
        if action != "urn:example:calculator/Add":
            return self.reply(400, "text/plain", f"unknown action {action}")

        a = re.search(r"<tns:a>(-?\d+)</tns:a>", text)
        b = re.search(r"<tns:b>(-?\d+)</tns:b>", text)
        if not a or not b:
            return self.reply(400, "text/plain", "a and b are required")
        a, b = int(a.group(1)), int(b.group(1))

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
