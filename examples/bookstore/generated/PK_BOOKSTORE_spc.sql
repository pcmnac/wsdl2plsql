CREATE OR REPLACE PACKAGE pk_bookstore AS

    -- TYPES

    -- array of {urn:example:bookstore}Book
    TYPE tp_va_book;

    -- {urn:example:bookstore}OrderLine
    TYPE tp_rc_order_line;

    -- array of {urn:example:bookstore}OrderLine
    TYPE tp_va_order_line;

    -- {urn:example:bookstore}Book
    TYPE tp_rc_book;

    -- {urn:example:bookstore}PlaceOrderResponse
    TYPE tp_rc_place_order_response;

    -- array of {http://www.w3.org/2001/XMLSchema}string
    TYPE tp_va_string;

    -- {http://schemas.xmlsoap.org/soap/envelope/}Fault
    TYPE tp_rc_fault;

    -- array of {urn:example:bookstore}Book
    TYPE tp_va_book IS VARRAY(100000) OF tp_rc_book;

    -- {urn:example:bookstore}OrderLine
    TYPE tp_rc_order_line IS RECORD (
        -- {urn:example:bookstore}isbn
        m_isbn CLOB,
        -- {urn:example:bookstore}quantity
        m_quantity INTEGER,
        -- @gift
        m_attr_gift BOOLEAN
    );

    -- array of {urn:example:bookstore}OrderLine
    TYPE tp_va_order_line IS VARRAY(100000) OF tp_rc_order_line;

    -- {urn:example:bookstore}Book
    TYPE tp_rc_book IS RECORD (
        -- {urn:example:bookstore}isbn
        m_isbn CLOB,
        -- {urn:example:bookstore}title
        m_title CLOB,
        -- {urn:example:bookstore}author
        m_author tp_va_string,
        -- {urn:example:bookstore}price
        m_price NUMBER,
        -- {urn:example:bookstore}published
        m_published TIMESTAMP WITH TIME ZONE,
        -- {urn:example:bookstore}inStock
        m_in_stock BOOLEAN,
        -- {urn:example:bookstore}cover
        m_cover BLOB,
        -- @id
        m_attr_id CLOB,
        -- @rating
        m_attr_rating INTEGER
    );

    -- {urn:example:bookstore}PlaceOrderResponse
    TYPE tp_rc_place_order_response IS RECORD (
        -- {urn:example:bookstore}orderId
        m_order_id CLOB,
        -- {urn:example:bookstore}total
        m_total NUMBER,
        -- {urn:example:bookstore}estimatedDelivery
        m_estimated_delivery TIMESTAMP WITH TIME ZONE
    );

    -- array of {http://www.w3.org/2001/XMLSchema}string
    TYPE tp_va_string IS VARRAY(100000) OF CLOB;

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
     * {urn:example:bookstore}GetBook
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_isbn {urn:example:bookstore}isbn
     * @param wp_url Service URL
     * 
     * @return {urn:example:bookstore}book
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_get_book (
        -- {urn:example:bookstore}isbn
        wp_isbn IN CLOB,
        -- url
        wp_url VARCHAR2 DEFAULT 'https://books.example.com/soap'
    )
    RETURN tp_rc_book;

    /**
     * {urn:example:bookstore}SearchBooks
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_query {urn:example:bookstore}query
     * @param wp_max_results {urn:example:bookstore}maxResults
     * @param wp_url Service URL
     * 
     * @return {urn:example:bookstore}book
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_search_books (
        -- {urn:example:bookstore}query
        wp_query IN CLOB,
        -- {urn:example:bookstore}maxResults
        wp_max_results IN INTEGER,
        -- url
        wp_url VARCHAR2 DEFAULT 'https://books.example.com/soap'
    )
    RETURN tp_va_book;

    /**
     * {urn:example:bookstore}PlaceOrder
     * 
     * @author wsdl2plsql (generated)
     * 
     * @param wp_customer {urn:example:bookstore}customer
     * @param wp_shipping {urn:example:bookstore}shipping
     * @param wp_line {urn:example:bookstore}line
     * @param wp_url Service URL
     * 
     * @return {urn:example:bookstore}PlaceOrderResult
     * 
     * @throws err_soap_fault
     * 
     */ 
    FUNCTION fc_place_order (
        -- {urn:example:bookstore}customer
        wp_customer IN CLOB,
        -- {urn:example:bookstore}shipping
        wp_shipping IN CLOB,
        -- {urn:example:bookstore}line
        wp_line IN tp_va_order_line,
        -- url
        wp_url VARCHAR2 DEFAULT 'https://books.example.com/soap'
    )
    RETURN tp_rc_place_order_response;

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

END pk_bookstore;
/
