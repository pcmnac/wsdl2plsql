CREATE OR REPLACE PACKAGE BODY pk_calc AS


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
    BEGIN

        wl_index := 1;
        wl_length := NVL(length(wp_data), 0);

        -- configure HTTP
        utl_http.set_response_error_check(enable => FALSE);
        utl_http.set_detailed_excp_support(enable => FALSE);

        -- send request
        wl_request := utl_http.begin_request(wp_url, 'POST','HTTP/1.1');
        utl_http.set_header(wl_request, 'Content-Type', 'text/xml');
        utl_http.set_header(wl_request, 'Content-Length', wl_length);

        IF wp_soap_action IS NOT NULL THEN
          utl_http.set_header(wl_request, 'SOAPAction', '"' || wp_soap_action || '"');
        END IF;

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
    FUNCTION fc_ws_add_request_type (
        -- int1
        wp_int1 IN INTEGER,
        -- url
        wp_url VARCHAR2
    )
    RETURN INTEGER
    AS
        wl_result INTEGER;
        wl_request CLOB;
        wl_response_status INTEGER;
        wl_response_text CLOB;
        wl_response XMLTYPE;
        wl_response_body XMLTYPE;
        wl_response_fault XMLTYPE;
        wl_temp_node XMLTYPE;
        wl_ns_map CLOB := 'xmlns:tns="http://www.oracle-base.com/webservices/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:SOAP-ENC="http://schemas.xmlsoap.org/soap/encoding/" xmlns:xsd="http://www.w3.org/2001/XMLSchema" xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:ns1="http://schemas.xmlsoap.org/wsdl/" xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/" ';
    BEGIN
        wl_request := 
            '<SOAP-ENV:Envelope ' || wl_ns_map || '>' ||
                '<SOAP-ENV:Header/>' ||
                '<SOAP-ENV:Body>' ||
                    '<tns:ws_addRequestType>' ||
                        '<int1>' || wp_int1 || '</int1>' || 
                    '</tns:ws_addRequestType>' ||
                '</SOAP-ENV:Body>' ||
            '</SOAP-ENV:Envelope>';


        pr_post(wp_url, wl_request, 'https://oracle-base.com/webservices/server.php/ws_add', wl_response_status, wl_response_text);
        BEGIN
            wl_response := XMLTYPE.createXml(wl_response_text);

        EXCEPTION
            when err_xml_parsing then
                raise_application_error(-20001, 'HTTP request failed with status ' || wl_response_status);
        END;
        IF wl_response.existsNode('/SOAP-ENV:Envelope/SOAP-ENV:Body/SOAP-ENV:Fault', wl_ns_map) = 1 THEN

            -- extract value of faultcode
            wl_temp_node := wl_response.extract('/SOAP-ENV:Envelope/SOAP-ENV:Body/SOAP-ENV:Fault/faultcode/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_faultcode := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of faultstring
            wl_temp_node := wl_response.extract('/SOAP-ENV:Envelope/SOAP-ENV:Body/SOAP-ENV:Fault/faultstring/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_faultstring := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            -- extract value of faultactor
            wl_temp_node := wl_response.extract('/SOAP-ENV:Envelope/SOAP-ENV:Body/SOAP-ENV:Fault/faultactor/child::node()', wl_ns_map);
            IF wl_temp_node IS NOT NULL THEN
                ex_soap_fault.m_faultactor := dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode);
            END IF;

            raise_application_error(-20001, dbms_lob.substr(ex_soap_fault.m_faultstring, 2000, 1));

        END IF;

        wl_response_body := wl_response.extract('/SOAP-ENV:Envelope/SOAP-ENV:Body/*/child::node()', wl_ns_map);

        -- extract value of int1
        wl_temp_node := wl_response_body.extract('/int1/child::node()', wl_ns_map);
        IF wl_temp_node IS NOT NULL THEN
            wl_result := (TO_NUMBER(dbms_xmlgen.convert(wl_temp_node.getClobVal(), dbms_xmlgen.entity_decode)));
        END IF;

        RETURN wl_result;
    END fc_ws_add_request_type;

END pk_calc;
/
