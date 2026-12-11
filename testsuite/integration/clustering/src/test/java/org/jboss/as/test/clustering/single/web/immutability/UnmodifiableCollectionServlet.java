/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.jboss.as.test.clustering.single.web.immutability;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Stores an unmodifiable collection containing a null element as a session attribute and reads it on subsequent requests,
 * which triggers the immutability check of the distributable session manager.
 *
 * @author Radoslav Husar
 */
@WebServlet(urlPatterns = UnmodifiableCollectionServlet.SERVLET_PATH)
public class UnmodifiableCollectionServlet extends HttpServlet {
    private static final long serialVersionUID = 5839128451270964392L;

    private static final String SERVLET_NAME = "unmodifiable";
    static final String SERVLET_PATH = "/" + SERVLET_NAME;
    static final String ATTRIBUTE = "list";
    static final String SIZE_HEADER = "size";

    public static URI createURI(URL baseURL) throws URISyntaxException {
        return baseURL.toURI().resolve(SERVLET_NAME);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(true);
        List<?> list = (List<?>) session.getAttribute(ATTRIBUTE);
        if (list == null) {
            // A leading null element, followed by an element not recognized as immutable,
            // ensures that the null element reaches the immutability predicates loaded from the deployment's modules
            list = Collections.unmodifiableList(Arrays.asList(null, new ArrayList<>()));
            session.setAttribute(ATTRIBUTE, list);
        }
        response.setHeader(SIZE_HEADER, String.valueOf(list.size()));
    }
}
