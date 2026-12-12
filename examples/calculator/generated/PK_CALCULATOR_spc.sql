CREATE OR REPLACE PACKAGE pk_calculator AS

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

END pk_calculator;
/
