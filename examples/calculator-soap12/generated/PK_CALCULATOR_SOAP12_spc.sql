CREATE OR REPLACE PACKAGE pk_calculator_soap12 AS

    -- TYPES

    -- {http://schemas.xmlsoap.org/soap/envelope/}SubCode
    TYPE tp_rc_sub_code;

    -- {http://schemas.xmlsoap.org/soap/envelope/}Code
    TYPE tp_rc_code;

    -- {http://schemas.xmlsoap.org/soap/envelope/}Reason
    TYPE tp_rc_reason;

    -- {http://schemas.xmlsoap.org/soap/envelope/}Fault
    TYPE tp_rc_fault;

    -- {http://schemas.xmlsoap.org/soap/envelope/}SubCode
    TYPE tp_rc_sub_code IS RECORD (
        -- {http://schemas.xmlsoap.org/soap/envelope/}Value
        m_value CLOB
    );

    -- {http://schemas.xmlsoap.org/soap/envelope/}Code
    TYPE tp_rc_code IS RECORD (
        -- {http://schemas.xmlsoap.org/soap/envelope/}Value
        m_value CLOB,
        -- {http://schemas.xmlsoap.org/soap/envelope/}SubCode
        m_sub_code tp_rc_sub_code
    );

    -- {http://schemas.xmlsoap.org/soap/envelope/}Reason
    TYPE tp_rc_reason IS RECORD (
        -- {http://schemas.xmlsoap.org/soap/envelope/}Text
        m_text CLOB
    );

    -- {http://schemas.xmlsoap.org/soap/envelope/}Fault
    TYPE tp_rc_fault IS RECORD (
        -- {http://schemas.xmlsoap.org/soap/envelope/}Code
        m_code tp_rc_code,
        -- {http://schemas.xmlsoap.org/soap/envelope/}Reason
        m_reason tp_rc_reason,
        -- {http://schemas.xmlsoap.org/soap/envelope/}Node
        m_node CLOB,
        -- {http://schemas.xmlsoap.org/soap/envelope/}Role
        m_role CLOB
    );

    -- EXCEPTIONS

    -- XmlParsing
    err_xml_parsing EXCEPTION;
    PRAGMA EXCEPTION_INIT(err_xml_parsing, -31011);

    -- SoapFault
    err_soap_fault EXCEPTION;
    ex_soap_fault tp_rc_fault;

    PRAGMA EXCEPTION_INIT(err_soap_fault, -20001);

    -- InputValidation
    err_input_validation EXCEPTION;
    PRAGMA EXCEPTION_INIT(err_input_validation, -20002);

    -- FUNCTIONS

    /**
     * {urn:example:calculator}Add
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_a {urn:example:calculator}a
     * @param wp_b {urn:example:calculator}b
     * @param wp_url Service URL
     * 
     * @return {urn:example:calculator}sum
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_add (
        -- {urn:example:calculator}a
        wp_a IN INTEGER,
        -- {urn:example:calculator}b
        wp_b IN INTEGER,
        -- url
        wp_url VARCHAR2 DEFAULT 'http://localhost:8080/calculator'
    )
    RETURN INTEGER;

    -- CLIENT CONFIGURATION (applies to the session, for every function of this package)

    -- Seconds to wait for the server; default 60.
    PROCEDURE pr_set_timeout(wp_seconds IN INTEGER);

    -- HTTP Basic authentication for the following calls; pr_clear_headers removes it.
    PROCEDURE pr_set_basic_auth(wp_user IN VARCHAR2, wp_password IN VARCHAR2);

    -- Oracle wallet with the certificates for https:// (UTL_HTTP.SET_WALLET).
    PROCEDURE pr_set_wallet(wp_path IN VARCHAR2, wp_password IN VARCHAR2 DEFAULT NULL);

    -- Extra HTTP header sent with every call, for example an API key.
    PROCEDURE pr_set_header(wp_name IN VARCHAR2, wp_value IN VARCHAR2);

    -- Forgets the extra headers and the Basic credentials.
    PROCEDURE pr_clear_headers;

END pk_calculator_soap12;
/
