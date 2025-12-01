package com.webhook.app.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SqlSolverService {

    private static final Logger logger = LoggerFactory.getLogger(SqlSolverService.class);

    public String solveSqlProblem(String regNo, String question) {
        logger.info("Solving SQL problem for regNo: {}", regNo);

        int lastTwoDigits = extractLastTwoDigits(regNo);
        boolean isOdd = lastTwoDigits % 2 != 0;

        logger.info("Last two digits: {}, Question type: {}", 
                     lastTwoDigits,
                     isOdd ? "ODD (Question 1)" : "EVEN (Question 2)");

        String solution = isOdd ? solveQuestion1() : solveQuestion2();

        logger.info("Generated SQL solution");
        return solution;
    }

    private int extractLastTwoDigits(String regNo) {
        String digits = regNo.replaceAll("[^0-9]", "");
        if (digits.length() >= 2) {
            return Integer.parseInt(digits.substring(digits.length() - 2));
        } else if (digits.length() == 1) {
            return Integer.parseInt(digits);
        }
        return 0;
    }

    /**
     * QUESTION 1 (Odd registration numbers)
     * Problem: Highest salaried employee per department, excluding payments on 1st of the month.
     */
    private String solveQuestion1() {
        return """
            SELECT 
                d.DEPARTMENT_NAME,
                t.MAX_SALARY AS SALARY,
                CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS EMPLOYEE_NAME,
                TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE
            FROM (
                SELECT 
                    emp.DEPARTMENT AS DEPARTMENT_ID,
                    emp.EMP_ID,
                    SUM(pay.AMOUNT) AS MAX_SALARY
                FROM EMPLOYEE emp
                JOIN PAYMENTS pay ON emp.EMP_ID = pay.EMP_ID
                WHERE DAY(pay.PAYMENT_TIME) <> 1
                GROUP BY emp.DEPARTMENT, emp.EMP_ID
            ) t
            JOIN (
                SELECT 
                    DEPARTMENT_ID,
                    MAX(MAX_SALARY) AS TOP_SAL
                FROM (
                    SELECT 
                        emp.DEPARTMENT AS DEPARTMENT_ID,
                        emp.EMP_ID,
                        SUM(pay.AMOUNT) AS MAX_SALARY
                    FROM EMPLOYEE emp
                    JOIN PAYMENTS pay ON emp.EMP_ID = pay.EMP_ID
                    WHERE DAY(pay.PAYMENT_TIME) <> 1
                    GROUP BY emp.DEPARTMENT, emp.EMP_ID
                ) x
                GROUP BY DEPARTMENT_ID
            ) m 
                ON t.DEPARTMENT_ID = m.DEPARTMENT_ID 
               AND t.MAX_SALARY = m.TOP_SAL
            JOIN EMPLOYEE e ON e.EMP_ID = t.EMP_ID
            JOIN DEPARTMENT d ON d.DEPARTMENT_ID = t.DEPARTMENT_ID
            ORDER BY d.DEPARTMENT_ID;
            """;
    }

    /**
     * QUESTION 2 (Even registration numbers)
     * Problem:
     * For each department:
     *   - Find employees with salary > 70000
     *   - Calculate AVG age
     *   - Produce list of up to 10 employee names
     *   - Order by department ID DESC
     */
    private String solveQuestion2() {
        return """
            SELECT 
                d.DEPARTMENT_NAME,
                AVG(TIMESTAMPDIFF(YEAR, e.DOB, CURDATE())) AS AVERAGE_AGE,
                GROUP_CONCAT(
                    CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME)
                    ORDER BY e.FIRST_NAME, e.LAST_NAME
                    SEPARATOR ', '
                ) AS EMPLOYEE_LIST
            FROM EMPLOYEE e
            JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
            JOIN PAYMENTS p ON e.EMP_ID = p.EMP_ID
            GROUP BY d.DEPARTMENT_ID
            HAVING SUM(CASE WHEN p.AMOUNT > 70000 THEN 1 ELSE 0 END) > 0
            ORDER BY d.DEPARTMENT_ID DESC
            LIMIT 10;
            """;
    }
}
