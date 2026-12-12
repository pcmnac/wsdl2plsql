CREATE OR REPLACE PACKAGE pk_weather AS

    -- TYPES

    -- {http://schemas.xmlsoap.org/soap/envelope/}Fault
    TYPE tp_rc_fault;

    -- {http://schemas.xmlsoap.org/soap/envelope/}Fault
    TYPE tp_rc_fault IS RECORD (
        -- faultcode
        m_faultcode CLOB,
        -- faultstring
        m_faultstring CLOB,
        -- faultactor
        m_faultactor CLOB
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
     * {urn:example:weather}GetTemperature
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_city city
     * @param wp_on on
     * @param wp_url Service URL
     * 
     * @return celsius
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_get_temperature (
        -- city
        wp_city IN CLOB,
        -- on
        wp_on IN TIMESTAMP WITH TIME ZONE,
        -- url
        wp_url VARCHAR2 DEFAULT 'http://localhost:8080/weather'
    )
    RETURN NUMBER;

    /**
     * {urn:example:weather}IsRaining
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_city city
     * @param wp_url Service URL
     * 
     * @return raining
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_is_raining (
        -- city
        wp_city IN CLOB,
        -- url
        wp_url VARCHAR2 DEFAULT 'http://localhost:8080/weather'
    )
    RETURN BOOLEAN;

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

END pk_weather;
/
