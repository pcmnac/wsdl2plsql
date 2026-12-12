SET SERVEROUTPUT ON;

BEGIN

    -- test skeleton for: fc_ping
    DECLARE

        wl_result CLOB;

        t NUMBER;
    BEGIN

        -- fill input parameters
        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_ping()');
        t := dbms_utility.get_time();
        wl_result := pk_contacts.fc_ping();

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result: ' || (dbms_xmlgen.convert(wl_result, dbms_xmlgen.entity_encode)));

    EXCEPTION

        WHEN pk_contacts.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_code:');
            dbms_output.put_line('        m_value: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_code.m_value, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('        m_sub_code:');
            dbms_output.put_line('            m_value: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_code.m_sub_code.m_value, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_reason:');
            dbms_output.put_line('        m_text: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_reason.m_text, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_node: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_node, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_role: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_role, dbms_xmlgen.entity_encode)));

        WHEN pk_contacts.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

    -- test skeleton for: fc_get_contacts
    DECLARE

        wl_result pk_contacts.tp_rc_array_of_contact;
        wl_filter CLOB;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_filter := 'abcdef';

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_get_contacts()');
        t := dbms_utility.get_time();
        wl_result := pk_contacts.fc_get_contacts(wl_filter);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result:');
        dbms_output.put_line('    m_contact <<varray[' || wl_result.m_contact.COUNT || ']>>:');
        FOR i2 IN 1..wl_result.m_contact.COUNT LOOP

            dbms_output.put_line('        m_contact(' || i2 || '):');
            dbms_output.put_line('            m_id: ' || wl_result.m_contact(i2).m_id);
            dbms_output.put_line('            m_name: ' || (dbms_xmlgen.convert(wl_result.m_contact(i2).m_name, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('            m_email: ' || (dbms_xmlgen.convert(wl_result.m_contact(i2).m_email, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('            m_phones:');
            dbms_output.put_line('                m_string <<varray[' || wl_result.m_contact(i2).m_phones.m_string.COUNT || ']>>:');
            FOR i3 IN 1..wl_result.m_contact(i2).m_phones.m_string.COUNT LOOP

                dbms_output.put_line('                    m_string(' || i3 || '): ' || (dbms_xmlgen.convert(wl_result.m_contact(i2).m_phones.m_string(i3), dbms_xmlgen.entity_encode)));

            END LOOP;
            dbms_output.put_line('            m_salary:');
            dbms_output.put_line('                m_value: ' || (TRIM(TO_CHAR(wl_result.m_contact(i2).m_salary.m_value, '9999999999.99'))));
            dbms_output.put_line('                m_attr_currency: ' || (dbms_xmlgen.convert(wl_result.m_contact(i2).m_salary.m_attr_currency, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('            m_birthday: ' || (TO_CHAR(wl_result.m_contact(i2).m_birthday,'YYYY-MM-DD"T"HH24:MI:SS.FF9TZH:TZM')));
            dbms_output.put_line('            m_any: ' || wl_result.m_contact(i2).m_any);

        END LOOP;

    EXCEPTION

        WHEN pk_contacts.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_code:');
            dbms_output.put_line('        m_value: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_code.m_value, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('        m_sub_code:');
            dbms_output.put_line('            m_value: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_code.m_sub_code.m_value, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_reason:');
            dbms_output.put_line('        m_text: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_reason.m_text, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_node: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_node, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_role: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_role, dbms_xmlgen.entity_encode)));

        WHEN pk_contacts.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

    -- test skeleton for: fc_save_contact
    DECLARE

        wl_result BOOLEAN;
        wl_contact pk_contacts.tp_rc_contact;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_contact.m_id := 1234567890;
        wl_contact.m_name := 'abcdef';
        wl_contact.m_email := 'abcdef';
        wl_contact.m_phones.m_string := pk_contacts.tp_va_string();

        FOR i2 IN 1..3 LOOP

            wl_contact.m_phones.m_string.EXTEND(1);
            wl_contact.m_phones.m_string(i2) := 'abcdef';

        END LOOP;
        wl_contact.m_salary.m_value := 1234567890;
        wl_contact.m_salary.m_attr_currency := 'abcdef';
        wl_contact.m_birthday := TO_TIMESTAMP_TZ('2014-01-01T12:55:10.456-03:00', 'YYYY-MM-DD"T"HH24:MI:SS.FF9TZH:TZM');
        wl_contact.m_any := NULL;

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_save_contact()');
        t := dbms_utility.get_time();
        wl_result := pk_contacts.fc_save_contact(wl_contact);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result: ' || (CASE wl_result WHEN true THEN 'true' ELSE 'false' END));

    EXCEPTION

        WHEN pk_contacts.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_code:');
            dbms_output.put_line('        m_value: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_code.m_value, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('        m_sub_code:');
            dbms_output.put_line('            m_value: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_code.m_sub_code.m_value, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_reason:');
            dbms_output.put_line('        m_text: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_reason.m_text, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_node: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_node, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_role: ' || (dbms_xmlgen.convert(pk_contacts.ex_soap_fault.m_role, dbms_xmlgen.entity_encode)));

        WHEN pk_contacts.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

END;
/

