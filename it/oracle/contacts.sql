-- The xs:any wildcard of the contacts example: raw XML out and in, against it/oracle/mock_soap.py.
SET SERVEROUTPUT ON
WHENEVER SQLERROR EXIT FAILURE

DECLARE
    wl_contacts pk_contacts.tp_rc_array_of_contact;
    wl_contact  pk_contacts.tp_rc_contact;
    wl_saved    BOOLEAN;
BEGIN
    wl_contacts := pk_contacts.fc_get_contacts('all', 'http://127.0.0.1:8080/contacts');
    IF wl_contacts.m_contact.COUNT <> 1 THEN
        raise_application_error(-20999, 'expected 1 contact, got ' || wl_contacts.m_contact.COUNT);
    END IF;
    IF wl_contacts.m_contact(1).m_name <> 'Ana' THEN
        raise_application_error(-20999, 'wrong name');
    END IF;
    -- simple content: the text goes to m_value and the attribute to its own field
    IF wl_contacts.m_contact(1).m_salary.m_value <> 1234.5
       OR wl_contacts.m_contact(1).m_salary.m_attr_currency <> 'BRL' THEN
        raise_application_error(-20999, 'simple content was not read');
    END IF;
    -- the element no field claimed arrives as XML, with its namespace and attribute
    IF wl_contacts.m_contact(1).m_any IS NULL
       OR dbms_lob.instr(wl_contacts.m_contact(1).m_any, 'level="gold"') = 0
       OR dbms_lob.instr(wl_contacts.m_contact(1).m_any, 'yes') = 0 THEN
        raise_application_error(-20999, 'xs:any content was not read: ' || wl_contacts.m_contact(1).m_any);
    END IF;
    -- and the claimed ones are not repeated in it
    IF dbms_lob.instr(wl_contacts.m_contact(1).m_any, '<tns:Name') > 0 THEN
        raise_application_error(-20999, 'xs:any swallowed a declared element');
    END IF;

    wl_contact.m_id := 7;
    wl_contact.m_name := 'Ana';
    wl_contact.m_birthday := SYSTIMESTAMP;
    wl_contact.m_salary.m_value := 1234.5;
    wl_contact.m_salary.m_attr_currency := 'BRL';
    wl_contact.m_any := '<ext:vip xmlns:ext="urn:ext">yes</ext:vip>';
    wl_saved := pk_contacts.fc_save_contact(wl_contact, 'http://127.0.0.1:8080/contacts');
    IF NOT wl_saved THEN
        raise_application_error(-20999, 'save returned false');
    END IF;

    -- a required nillable element without a value goes out as xsi:nil (the mock rejects anything else)
    wl_contact.m_name := 'NoBirthday';
    wl_contact.m_birthday := NULL;
    wl_saved := pk_contacts.fc_save_contact(wl_contact, 'http://127.0.0.1:8080/contacts');

    dbms_output.put_line('contacts client: OK');
END;
/
