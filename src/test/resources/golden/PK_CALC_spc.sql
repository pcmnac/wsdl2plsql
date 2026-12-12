CREATE OR REPLACE PACKAGE pk_calc AS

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
     * {http://www.oracle-base.com/webservices/}ws_addRequestType
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_int1 int1
     * @param wp_url Service URL
     * 
     * @return int1
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_ws_add_request_type (
        -- int1
        wp_int1 IN INTEGER,
        -- url
        wp_url VARCHAR2 DEFAULT 'https://oracle-base.com:443/webservices/server.php'
    )
    RETURN INTEGER;

END pk_calc;
/
