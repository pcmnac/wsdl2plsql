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

END pk_weather;
/
