SET SERVEROUTPUT ON;

BEGIN

    -- test skeleton for: fc_add
    DECLARE

        wl_result INTEGER;
        wl_a INTEGER;
        wl_b INTEGER;

        t NUMBER;
    BEGIN

        -- fill input parameters
        wl_a := 1234567890;

        wl_b := 1234567890;

        dbms_output.put_line('---------------------------');
        dbms_output.put_line('Invoking fc_add()');
        t := dbms_utility.get_time();
        wl_result := pk_calculator_soap12.fc_add(wl_a, wl_b);

        dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
        dbms_output.put_line('wl_result: ' || wl_result);

    EXCEPTION

        WHEN pk_calculator_soap12.err_soap_fault THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('ex_soap_fault:');
            dbms_output.put_line('    m_code:');
            dbms_output.put_line('        m_value: ' || (dbms_xmlgen.convert(pk_calculator_soap12.ex_soap_fault.m_code.m_value, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('        m_sub_code:');
            dbms_output.put_line('            m_value: ' || (dbms_xmlgen.convert(pk_calculator_soap12.ex_soap_fault.m_code.m_sub_code.m_value, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_reason:');
            dbms_output.put_line('        m_text: ' || (dbms_xmlgen.convert(pk_calculator_soap12.ex_soap_fault.m_reason.m_text, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_node: ' || (dbms_xmlgen.convert(pk_calculator_soap12.ex_soap_fault.m_node, dbms_xmlgen.entity_encode)));
            dbms_output.put_line('    m_role: ' || (dbms_xmlgen.convert(pk_calculator_soap12.ex_soap_fault.m_role, dbms_xmlgen.entity_encode)));

        WHEN pk_calculator_soap12.err_input_validation THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('Input Validation: ' || sqlcode || ' - ' || sqlerrm);

        WHEN OTHERS THEN

            dbms_output.put_line('network time: ' || round((dbms_utility.get_time() - t) * 10) || 'ms');
            dbms_output.put_line('OTHERS: ' || sqlcode || ' - ' || sqlerrm);
    END;

END;
/

