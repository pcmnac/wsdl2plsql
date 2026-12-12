CREATE OR REPLACE PACKAGE pk_contacts AS

    -- TYPES

    -- {http://contacts.example.com/}Contact
    TYPE tp_rc_contact;

    -- {http://contacts.example.com/}ArrayOfContact
    TYPE tp_rc_array_of_contact;

    -- {http://contacts.example.com/}ArrayOfString
    TYPE tp_rc_array_of_string;

    -- {http://contacts.example.com/}Money
    TYPE tp_rc_money;

    -- array of {http://contacts.example.com/}Contact
    TYPE tp_va_contact;

    -- {http://schemas.xmlsoap.org/soap/envelope/}SubCode
    TYPE tp_rc_sub_code;

    -- {http://schemas.xmlsoap.org/soap/envelope/}Code
    TYPE tp_rc_code;

    -- {http://schemas.xmlsoap.org/soap/envelope/}Reason
    TYPE tp_rc_reason;

    -- array of {http://www.w3.org/2001/XMLSchema}string
    TYPE tp_va_string;

    -- {http://schemas.xmlsoap.org/soap/envelope/}Fault
    TYPE tp_rc_fault;

    -- {http://contacts.example.com/}Contact
    TYPE tp_rc_contact IS RECORD (
        -- {http://contacts.example.com/}Id
        m_id INTEGER,
        -- {http://contacts.example.com/}Name
        m_name CLOB,
        -- {http://contacts.example.com/}Email
        m_email CLOB,
        -- {http://contacts.example.com/}Phones
        m_phones tp_rc_array_of_string,
        -- {http://contacts.example.com/}Salary
        m_salary tp_rc_money,
        -- {http://contacts.example.com/}Birthday
        m_birthday TIMESTAMP WITH TIME ZONE,
        -- any
        m_any CLOB
    );

    -- {http://contacts.example.com/}ArrayOfContact
    TYPE tp_rc_array_of_contact IS RECORD (
        -- {http://contacts.example.com/}Contact
        m_contact tp_va_contact
    );

    -- {http://contacts.example.com/}ArrayOfString
    TYPE tp_rc_array_of_string IS RECORD (
        -- {http://contacts.example.com/}string
        m_string tp_va_string
    );

    -- {http://contacts.example.com/}Money
    TYPE tp_rc_money IS RECORD (
        -- text content
        m_value NUMBER,
        -- @currency
        m_attr_currency CLOB
    );

    -- array of {http://contacts.example.com/}Contact
    TYPE tp_va_contact IS VARRAY(100000) OF tp_rc_contact;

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

    -- array of {http://www.w3.org/2001/XMLSchema}string
    TYPE tp_va_string IS VARRAY(100000) OF CLOB;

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
     * {http://contacts.example.com/}Ping
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_url Service URL
     * 
     * @return {http://contacts.example.com/}PingResult
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_ping (
        -- url
        wp_url VARCHAR2 DEFAULT 'http://localhost/ContactService.asmx'
    )
    RETURN CLOB;

    /**
     * {http://contacts.example.com/}GetContacts
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_filter {http://contacts.example.com/}filter
     * @param wp_url Service URL
     * 
     * @return {http://contacts.example.com/}GetContactsResult
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_get_contacts (
        -- {http://contacts.example.com/}filter
        wp_filter IN CLOB,
        -- url
        wp_url VARCHAR2 DEFAULT 'http://localhost/ContactService.asmx'
    )
    RETURN tp_rc_array_of_contact;

    /**
     * {http://contacts.example.com/}SaveContact
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_contact {http://contacts.example.com/}contact
     * @param wp_url Service URL
     * 
     * @return {http://contacts.example.com/}SaveContactResult
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_save_contact (
        -- {http://contacts.example.com/}contact
        wp_contact IN tp_rc_contact,
        -- url
        wp_url VARCHAR2 DEFAULT 'http://localhost/ContactService.asmx'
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

END pk_contacts;
/
