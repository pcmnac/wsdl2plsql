CREATE OR REPLACE PACKAGE BODY pk_contacts AS


    -- Client configuration, kept per session (see the specification).
    g_timeout       PLS_INTEGER := 60;
    g_auth_user     VARCHAR2(512);
    g_auth_password VARCHAR2(512);

    TYPE tp_header_map IS TABLE OF VARCHAR2(4000) INDEX BY VARCHAR2(256);
    g_headers       tp_header_map;

    PROCEDURE pr_set_timeout(wp_seconds IN INTEGER)
    IS
    BEGIN
        g_timeout := wp_seconds;
    END pr_set_timeout;

    PROCEDURE pr_set_basic_auth(wp_user IN VARCHAR2, wp_password IN VARCHAR2)
    IS
    BEGIN
        g_auth_user := wp_user;
        g_auth_password := wp_password;
    END pr_set_basic_auth;

    PROCEDURE pr_set_wallet(wp_path IN VARCHAR2, wp_password IN VARCHAR2 DEFAULT NULL)
    IS
    BEGIN
        utl_http.set_wallet(wp_path, wp_password);
    END pr_set_wallet;

    PROCEDURE pr_set_header(wp_name IN VARCHAR2, wp_value IN VARCHAR2)
    IS
    BEGIN
        g_headers(wp_name) := wp_value;
    END pr_set_header;

    PROCEDURE pr_clear_headers
    IS
    BEGIN
        g_headers.DELETE;
        g_auth_user := NULL;
        g_auth_password := NULL;
    END pr_clear_headers;

    PROCEDURE pr_post
    (
        wp_url IN VARCHAR2,
        wp_data IN CLOB,
        wp_soap_action VARCHAR2 DEFAULT NULL,
        wp_response_status OUT INTEGER,
        wp_response_body OUT CLOB
    )
    IS
        --
        wl_request  utl_http.req;
        wl_response utl_http.resp;
        wl_buffer   CLOB;
        wl_chunk    VARCHAR2(4000);
        wl_length   NUMBER;
        wl_index    NUMBER;
        wl_dbms_max NUMBER := 10000;
        wl_header_name VARCHAR2(256);
    BEGIN

        wl_index := 1;
        -- Content-Length counts bytes, not characters: the body is sent as UTF-8.
        wl_length := 0;
        FOR wl_i IN 0 .. CEIL(NVL(length(wp_data), 0) / 4000) - 1 LOOP
            wl_length := wl_length + utl_raw.length(utl_i18n.string_to_raw(substr(wp_data, wl_i * 4000 + 1, 4000), 'AL32UTF8'));
        END LOOP;

        -- configure HTTP
        utl_http.set_response_error_check(enable => FALSE);
        utl_http.set_detailed_excp_support(enable => FALSE);
        utl_http.set_transfer_timeout(g_timeout);
        utl_http.set_body_charset('UTF-8');

        -- send request
        wl_request := utl_http.begin_request(wp_url, 'POST','HTTP/1.1');

        IF g_auth_user IS NOT NULL THEN
            utl_http.set_authentication(wl_request, g_auth_user, g_auth_password, 'Basic', FALSE);
        END IF;
        wl_header_name := g_headers.FIRST;
        WHILE wl_header_name IS NOT NULL LOOP
            utl_http.set_header(wl_request, wl_header_name, g_headers(wl_header_name));
            wl_header_name := g_headers.NEXT(wl_header_name);
        END LOOP;
        -- SOAP 1.2: the action travels as a parameter of the media type
        IF wp_soap_action IS NOT NULL THEN
          utl_http.set_header(wl_request, 'Content-Type', 'application/soap+xml; charset=utf-8; action="' || wp_soap_action || '"');
        ELSE
          utl_http.set_header(wl_request, 'Content-Type', 'application/soap+xml; charset=utf-8');
        END IF;
        utl_http.set_header(wl_request, 'Content-Length', wl_length);

        WHILE wl_index <= wl_length LOOP
            utl_http.write_text(wl_request, substr(wp_data, wl_index, 4000));
            wl_index := wl_index + 4000;
        END LOOP;

        -- get response
        wl_response := utl_http.get_response(wl_request);
        wp_response_status := wl_response.status_code;
        dbms_lob.createtemporary(wl_buffer, FALSE);
        BEGIN
            LOOP
                utl_http.read_text(wl_response, wl_chunk, 4000);
                dbms_lob.writeappend(wl_buffer, length(wl_chunk), wl_chunk);
            END LOOP;
        EXCEPTION
            WHEN utl_http.end_of_body THEN NULL;
        END;
        utl_http.end_response(wl_response);


        wp_response_body := wl_buffer;

    EXCEPTION
        WHEN OTHERS THEN
            -- do not leave the connection open when the call fails half way
            BEGIN utl_http.end_response(wl_response); EXCEPTION WHEN OTHERS THEN NULL; END;
            BEGIN utl_http.end_request(wl_request); EXCEPTION WHEN OTHERS THEN NULL; END;
            RAISE;
    END pr_post;

    FUNCTION fc_to_date(
        wp_string varchar2
    )
    RETURN TIMESTAMP WITH TIME ZONE
    AS
        wl_result TIMESTAMP WITH TIME ZONE;
        wl_oracle_format VARCHAR2(100);
    BEGIN

        IF (regexp_instr(wp_string, '\d{4}-\d{2}-\d{2}(([+-]\d{2}:\d{2})Z])?') > 0) THEN
            wl_oracle_format := 'YYYY-MM-DDTZH:TZM';
        ELSIF (regexp_instr(wp_string, '\d{4}-\d{2}(([+-]\d{2}:\d{2})Z])?') > 0) THEN
            wl_oracle_format := 'YYYY-MMTZH:TZM';
        ELSIF (regexp_instr(wp_string, '\d{4}(([+-]\d{2}:\d{2})Z])?') > 0) THEN
            wl_oracle_format := 'YYYYTZH:TZM';
        END IF;

        RETURN to_timestamp_tz(wp_string, wl_oracle_format);

    END fc_to_date;

    FUNCTION fc_to_time(
        wp_string varchar2
    )
    RETURN TIMESTAMP WITH TIME ZONE
    AS
        wl_result TIMESTAMP WITH TIME ZONE;
        wl_oracle_format VARCHAR2(100);
    BEGIN

        IF (regexp_instr(wp_string, '\d{2}:\d{2}(:\d{2})?(.\d{0,6})?([+-]\d{2}:\d{2})?') > 0) THEN
            wl_oracle_format := 'HH24:MI:SS.FF9TZH:TZM';
        END IF;

        RETURN to_timestamp_tz(wp_string, wl_oracle_format);

    END fc_to_time;

    FUNCTION fc_to_datetime(
        wp_string varchar2
    )
    RETURN TIMESTAMP WITH TIME ZONE
    AS
        wl_result TIMESTAMP WITH TIME ZONE;
        wl_oracle_format VARCHAR2(100);
    BEGIN

        IF (regexp_instr(wp_string, '\d{4}-\d{2}-\d{2}(T\d{2}:\d{2})?(:\d{2})?(.\d{0,6})?([+-]\d{2}:\d{2})?') > 0) THEN
            wl_oracle_format := 'YYYY-MM-DD"T"HH24:MI:SS.FF9TZH:TZM'; --show errors
        END IF;

        RETURN to_timestamp_tz(wp_string, wl_oracle_format);

    END fc_to_datetime;

    FUNCTION decode_base64(p_clob_in in clob) RETURN blob is
        v_blob blob;
        v_result blob;
        v_offset integer;
        v_buffer_size binary_integer := 48;
        v_buffer_varchar varchar2(48);
        v_buffer_raw raw(48);
      begin
        IF p_clob_in is null then
          RETURN null;
        END IF;
        dbms_lob.createtemporary(v_blob, true);
        v_offset := 1;
        FOR i in 1 .. ceil(dbms_lob.getlength(p_clob_in) / v_buffer_size) LOOP
          dbms_lob.read(p_clob_in, v_buffer_size, v_offset, v_buffer_varchar);
          v_buffer_raw := utl_raw.cast_to_raw(v_buffer_varchar);
          v_buffer_raw := utl_encode.base64_decode(v_buffer_raw);
          dbms_lob.writeappend(v_blob, utl_raw.length(v_buffer_raw), v_buffer_raw);
          v_offset := v_offset + v_buffer_size;
        END LOOP;
        v_result := v_blob;
        dbms_lob.freetemporary(v_blob);
        RETURN v_result;
      END decode_base64;

      FUNCTION encode_base64(p_blob_in in blob) RETURN clob is
        v_clob clob;
        v_result clob;
        v_offset integer;
        v_chunk_size binary_integer := (48 / 4) * 3;
        v_buffer_varchar varchar2(48);
        v_buffer_raw raw(48);
      begin
        IF p_blob_in is null then
          RETURN null;
        END IF;
        dbms_lob.createtemporary(v_clob, true);
        v_offset := 1;
        FOR i in 1 .. ceil(dbms_lob.getlength(p_blob_in) / v_chunk_size) LOOP
          dbms_lob.read(p_blob_in, v_chunk_size, v_offset, v_buffer_raw);
          v_buffer_raw := utl_encode.base64_encode(v_buffer_raw);
          v_buffer_varchar := utl_raw.cast_to_varchar2(v_buffer_raw);
          dbms_lob.writeappend(v_clob, length(v_buffer_varchar), v_buffer_varchar);
          v_offset := v_offset + v_chunk_size;
        END LOOP;
        v_result := v_clob;
        dbms_lob.freetemporary(v_clob);
        RETURN v_result;
    END encode_base64;
    FUNCTION fc_ping (
        -- url
        wp_url VARCHAR2
    )
    RETURN CLOB
    AS
        wl_result CLOB;
        wl_request CLOB;
        wl_response_status INTEGER;
        wl_response_text CLOB;
        wl_response XMLTYPE;
        wl_response_body XMLTYPE;
        wl_response_fault XMLTYPE;
        wl_temp_node XMLTYPE;
        wl_ns_map CLOB := 'xmlns:tns="http://contacts.example.com/" xmlns:soap12="http://schemas.xmlsoap.org/wsdl/soap12/" xmlns:s="http://www.w3.org/2001/XMLSchema" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soapenv="http://www.w3.org/2003/05/soap-envelope" ';
    BEGIN
        wl_request := 
            '<soapenv:Envelope ' || wl_ns_map || '>' ||
                '<soapenv:Header/>' ||
                '<soapenv:Body>' ||
                    '<tns:Ping>' ||
                    '</tns:Ping>' ||
                '</soapenv:Body>' ||
            '</soapenv:Envelope>';


        pr_post(wp_url, wl_request, 'http://contacts.example.com/Ping', wl_response_status, wl_response_text);
        BEGIN
            wl_response := XMLTYPE.createXml(wl_response_text);

        EXCEPTION
            when err_xml_parsing then
                raise_application_error(-20001, 'HTTP request failed with status ' || wl_response_status);
        END;
        IF wl_response.existsNode('/soapenv:Envelope/soapenv:Body/soapenv:Fault', wl_ns_map) = 1 THEN

            -- extract value of soapenv:Value
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Code/soapenv:Value/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_code.m_value := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Value
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Code/soapenv:SubCode/soapenv:Value/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_code.m_sub_code.m_value := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Text
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Reason/soapenv:Text/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_reason.m_text := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Node
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Node/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_node := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Role
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Role/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_role := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            raise_application_error(-20001, dbms_lob.substr(ex_soap_fault.m_reason.m_text, 2000, 1));

        END IF;

        IF wl_response_status NOT BETWEEN 200 AND 299 THEN
            raise_application_error(-20001, 'HTTP request failed with status ' || wl_response_status);
        END IF;

        wl_response_body := wl_response.extract('/soapenv:Envelope/soapenv:Body/*/child::node()', wl_ns_map);

        -- extract value of tns:PingResult
        wl_temp_node := wl_response_body.extract('/tns:PingResult/child::node()', wl_ns_map);
        IF wl_temp_node IS NOT NULL THEN
            wl_result := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
        END IF;

        RETURN wl_result;
    END fc_ping;

    FUNCTION fc_get_contacts (
        -- {http://contacts.example.com/}filter
        wp_filter IN CLOB,
        -- url
        wp_url VARCHAR2
    )
    RETURN tp_rc_array_of_contact
    AS
        wl_result tp_rc_array_of_contact;
        wl_request CLOB;
        wl_response_status INTEGER;
        wl_response_text CLOB;
        wl_response XMLTYPE;
        wl_response_body XMLTYPE;
        wl_response_fault XMLTYPE;
        wl_temp_node XMLTYPE;
        wl_ns_map CLOB := 'xmlns:tns="http://contacts.example.com/" xmlns:soap12="http://schemas.xmlsoap.org/wsdl/soap12/" xmlns:s="http://www.w3.org/2001/XMLSchema" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soapenv="http://www.w3.org/2003/05/soap-envelope" ';
    BEGIN
        wl_request := 
            '<soapenv:Envelope ' || wl_ns_map || '>' ||
                '<soapenv:Header/>' ||
                '<soapenv:Body>' ||
                    '<tns:GetContacts>' ||'';

                        IF wp_filter IS NOT NULL THEN
                            wl_request := wl_request || '<tns:filter>' || (dbms_xmlgen.convert(wp_filter, dbms_xmlgen.entity_encode)) || '</tns:filter>';
                        END IF;
                        wl_request := wl_request || 
                    '</tns:GetContacts>' ||
                '</soapenv:Body>' ||
            '</soapenv:Envelope>';


        pr_post(wp_url, wl_request, 'http://contacts.example.com/GetContacts', wl_response_status, wl_response_text);
        BEGIN
            wl_response := XMLTYPE.createXml(wl_response_text);

        EXCEPTION
            when err_xml_parsing then
                raise_application_error(-20001, 'HTTP request failed with status ' || wl_response_status);
        END;
        IF wl_response.existsNode('/soapenv:Envelope/soapenv:Body/soapenv:Fault', wl_ns_map) = 1 THEN

            -- extract value of soapenv:Value
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Code/soapenv:Value/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_code.m_value := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Value
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Code/soapenv:SubCode/soapenv:Value/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_code.m_sub_code.m_value := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Text
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Reason/soapenv:Text/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_reason.m_text := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Node
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Node/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_node := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Role
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Role/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_role := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            raise_application_error(-20001, dbms_lob.substr(ex_soap_fault.m_reason.m_text, 2000, 1));

        END IF;

        IF wl_response_status NOT BETWEEN 200 AND 299 THEN
            raise_application_error(-20001, 'HTTP request failed with status ' || wl_response_status);
        END IF;

        wl_response_body := wl_response.extract('/soapenv:Envelope/soapenv:Body/*/child::node()', wl_ns_map);

        DECLARE
            i2 NUMBER := 1;
        BEGIN
            -- initializes wl_result.m_contact
            wl_result.m_contact := tp_va_contact();

            WHILE wl_response_body.existsNode('/tns:GetContactsResult/tns:Contact[' || i2 || ']', wl_ns_map) = 1 LOOP
                -- extends varray wl_result.m_contact
                wl_result.m_contact.extend(1);

                -- extract value of tns:Id
                wl_temp_node := wl_response_body.extract('/tns:GetContactsResult/tns:Contact[' || i2 || ']/tns:Id/child::node()', wl_ns_map);
                IF wl_temp_node IS NOT NULL THEN
                    wl_result.m_contact(i2).m_id := (TO_NUMBER(dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode)));
                END IF;

                -- extract value of tns:Name
                wl_temp_node := wl_response_body.extract('/tns:GetContactsResult/tns:Contact[' || i2 || ']/tns:Name/child::node()', wl_ns_map);
                IF wl_temp_node IS NOT NULL THEN
                    wl_result.m_contact(i2).m_name := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
                END IF;

                -- extract value of tns:Email
                wl_temp_node := wl_response_body.extract('/tns:GetContactsResult/tns:Contact[' || i2 || ']/tns:Email/child::node()', wl_ns_map);
                IF wl_temp_node IS NOT NULL THEN
                    wl_result.m_contact(i2).m_email := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
                END IF;

                DECLARE
                    i4 NUMBER := 1;
                BEGIN
                    -- initializes wl_result.m_contact(i2).m_phones.m_string
                    wl_result.m_contact(i2).m_phones.m_string := tp_va_string();

                    WHILE wl_response_body.existsNode('/tns:GetContactsResult/tns:Contact[' || i2 || ']/tns:Phones/tns:string[' || i4 || ']', wl_ns_map) = 1 LOOP
                        -- extends varray wl_result.m_contact(i2).m_phones.m_string
                        wl_result.m_contact(i2).m_phones.m_string.extend(1);

                        -- extract value of tns:string[' || i4 || ']
                        wl_temp_node := wl_response_body.extract('/tns:GetContactsResult/tns:Contact[' || i2 || ']/tns:Phones/tns:string[' || i4 || ']/child::node()', wl_ns_map);
                        IF wl_temp_node IS NOT NULL THEN
                            wl_result.m_contact(i2).m_phones.m_string(i4) := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
                        END IF;
                        i4 := i4 + 1;
                    END LOOP;
                END;

                -- extract the text of tns:Salary
                wl_temp_node := wl_response_body.extract('/tns:GetContactsResult/tns:Contact[' || i2 || ']/tns:Salary/child::node()', wl_ns_map);
                IF wl_temp_node IS NOT NULL THEN
                    wl_result.m_contact(i2).m_salary.m_value := (TO_NUMBER(dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode), '9999999999.99'));
                END IF;

                -- extract attribute currency
                wl_temp_node := wl_response_body.extract('/tns:GetContactsResult/tns:Contact[' || i2 || ']/tns:Salary/@currency', wl_ns_map);
                IF wl_temp_node IS NOT NULL THEN
                    wl_result.m_contact(i2).m_salary.m_attr_currency := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
                END IF;

                -- extract value of tns:Birthday
                wl_temp_node := wl_response_body.extract('/tns:GetContactsResult/tns:Contact[' || i2 || ']/tns:Birthday/child::node()', wl_ns_map);
                IF wl_temp_node IS NOT NULL THEN
                    wl_result.m_contact(i2).m_birthday := (fc_to_datetime(dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode)));
                END IF;

                -- extract the xs:any content
                wl_temp_node := wl_response_body.extract('/tns:GetContactsResult/tns:Contact[' || i2 || ']/*[not(local-name()="Id" or local-name()="Name" or local-name()="Email" or local-name()="Phones" or local-name()="Salary" or local-name()="Birthday")]', wl_ns_map);
                IF wl_temp_node IS NOT NULL THEN
                    wl_result.m_contact(i2).m_any := wl_temp_node.getClobVal();
                END IF;
                i2 := i2 + 1;
            END LOOP;
        END;

        RETURN wl_result;
    END fc_get_contacts;

    FUNCTION fc_save_contact (
        -- {http://contacts.example.com/}contact
        wp_contact IN tp_rc_contact,
        -- url
        wp_url VARCHAR2
    )
    RETURN BOOLEAN
    AS
        wl_result BOOLEAN;
        wl_request CLOB;
        wl_response_status INTEGER;
        wl_response_text CLOB;
        wl_response XMLTYPE;
        wl_response_body XMLTYPE;
        wl_response_fault XMLTYPE;
        wl_temp_node XMLTYPE;
        wl_ns_map CLOB := 'xmlns:tns="http://contacts.example.com/" xmlns:soap12="http://schemas.xmlsoap.org/wsdl/soap12/" xmlns:s="http://www.w3.org/2001/XMLSchema" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/" xmlns:soapenv="http://www.w3.org/2003/05/soap-envelope" ';
    BEGIN
        wl_request := 
            '<soapenv:Envelope ' || wl_ns_map || '>' ||
                '<soapenv:Header/>' ||
                '<soapenv:Body>' ||
                    '<tns:SaveContact>' ||'';
                        DECLARE
                            wl_record_xml6 CLOB;
                        BEGIN
                            wl_record_xml6 := 

                            '<tns:Id>' || wp_contact.m_id || '</tns:Id>' || '';

                            IF wp_contact.m_name IS NOT NULL THEN
                                wl_record_xml6 := wl_record_xml6 || '<tns:Name>' || (dbms_xmlgen.convert(wp_contact.m_name, dbms_xmlgen.entity_encode)) || '</tns:Name>';
                            END IF;
                            wl_record_xml6 := wl_record_xml6 || '';

                            IF wp_contact.m_email IS NOT NULL THEN
                                wl_record_xml6 := wl_record_xml6 || '<tns:Email>' || (dbms_xmlgen.convert(wp_contact.m_email, dbms_xmlgen.entity_encode)) || '</tns:Email>';
                            END IF;
                            wl_record_xml6 := wl_record_xml6 || '';
                            DECLARE
                                wl_record_xml7 CLOB;
                            BEGIN
                                wl_record_xml7 := 
                                '';

                                IF wp_contact.m_phones.m_string IS NOT NULL AND wp_contact.m_phones.m_string.COUNT > 0 THEN
                                FOR i8 IN wp_contact.m_phones.m_string.FIRST..wp_contact.m_phones.m_string.LAST LOOP
                                        wl_record_xml7 := wl_record_xml7 ||
'';

                                        IF wp_contact.m_phones.m_string(i8) IS NOT NULL THEN
                                            wl_record_xml7 := wl_record_xml7 || '<tns:string>' || (dbms_xmlgen.convert(wp_contact.m_phones.m_string(i8), dbms_xmlgen.entity_encode)) || '</tns:string>';
                                        END IF;
                                        wl_record_xml7 := wl_record_xml7 ||                                         '';
                                    END LOOP;
                                END IF;

                                wl_record_xml7 := wl_record_xml7 ||

                                '';
                                IF wl_record_xml7 IS NOT NULL THEN 
                                    wl_record_xml6 := wl_record_xml6 || '<tns:Phones' || '' || '>' || wl_record_xml7 || '</tns:Phones>';
                                END IF;
                            END;
                            wl_record_xml6 := wl_record_xml6 ||

'';
                            DECLARE
                                wl_record_xml7 CLOB;
                            BEGIN
                                wl_record_xml7 := 
                                (TRIM(TO_CHAR(wp_contact.m_salary.m_value, '9999999999.99'))) ||                                 '';
                                IF wl_record_xml7 IS NOT NULL THEN 
                                    wl_record_xml6 := wl_record_xml6 || '<tns:Salary' || CASE WHEN wp_contact.m_salary.m_attr_currency IS NOT NULL THEN ' currency="' || (dbms_xmlgen.convert(wp_contact.m_salary.m_attr_currency, dbms_xmlgen.entity_encode)) || '"' END || '>' || wl_record_xml7 || '</tns:Salary>';
                                END IF;
                            END;
                            wl_record_xml6 := wl_record_xml6 ||


                            CASE WHEN wp_contact.m_birthday IS NULL THEN '<tns:Birthday xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:nil="true"/>' ELSE '<tns:Birthday>' || (TO_CHAR(wp_contact.m_birthday,'YYYY-MM-DD"T"HH24:MI:SS.FF9TZH:TZM')) || '</tns:Birthday>' END || '';

                            IF wp_contact.m_any IS NOT NULL THEN
                                wl_record_xml6 := wl_record_xml6 || wp_contact.m_any;
                            END IF;
                            wl_record_xml6 := wl_record_xml6 ||                             '';
                            IF wl_record_xml6 IS NOT NULL THEN 
                                wl_request := wl_request || '<tns:contact' || '' || '>' || wl_record_xml6 || '</tns:contact>';
                            END IF;
                        END;
                        wl_request := wl_request ||


                    '</tns:SaveContact>' ||
                '</soapenv:Body>' ||
            '</soapenv:Envelope>';


        pr_post(wp_url, wl_request, 'http://contacts.example.com/SaveContact', wl_response_status, wl_response_text);
        BEGIN
            wl_response := XMLTYPE.createXml(wl_response_text);

        EXCEPTION
            when err_xml_parsing then
                raise_application_error(-20001, 'HTTP request failed with status ' || wl_response_status);
        END;
        IF wl_response.existsNode('/soapenv:Envelope/soapenv:Body/soapenv:Fault', wl_ns_map) = 1 THEN

            -- extract value of soapenv:Value
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Code/soapenv:Value/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_code.m_value := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Value
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Code/soapenv:SubCode/soapenv:Value/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_code.m_sub_code.m_value := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Text
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Reason/soapenv:Text/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_reason.m_text := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Node
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Node/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_node := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of soapenv:Role
            wl_temp_node := wl_response.extract('/soapenv:Envelope/soapenv:Body/soapenv:Fault/soapenv:Role/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_role := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            raise_application_error(-20001, dbms_lob.substr(ex_soap_fault.m_reason.m_text, 2000, 1));

        END IF;

        IF wl_response_status NOT BETWEEN 200 AND 299 THEN
            raise_application_error(-20001, 'HTTP request failed with status ' || wl_response_status);
        END IF;

        wl_response_body := wl_response.extract('/soapenv:Envelope/soapenv:Body/*/child::node()', wl_ns_map);

        -- extract value of tns:SaveContactResult
        wl_temp_node := wl_response_body.extract('/tns:SaveContactResult/child::node()', wl_ns_map);
        IF wl_temp_node IS NOT NULL THEN
            wl_result := (CASE LOWER(dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode)) WHEN 'true' THEN true ELSE false END);
        END IF;

        RETURN wl_result;
    END fc_save_contact;

END pk_contacts;
/
