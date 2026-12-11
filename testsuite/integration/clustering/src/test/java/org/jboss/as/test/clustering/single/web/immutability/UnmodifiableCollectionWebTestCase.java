/*
 * Copyright The WildFly Authors
 * SPDX-License-Identifier: Apache-2.0
 */
package org.jboss.as.test.clustering.single.web.immutability;

import static org.jboss.as.test.clustering.cluster.AbstractClusteringTestCase.DEPLOYMENT_1;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.URL;

import jakarta.servlet.http.HttpServletResponse;

import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.container.test.api.OperateOnDeployment;
import org.jboss.arquillian.junit5.ArquillianExtension;
import org.jboss.arquillian.test.api.ArquillianResource;
import org.jboss.as.test.clustering.single.web.SimpleWebTestCase;
import org.jboss.as.test.http.util.TestHttpClientUtils;
import org.jboss.shrinkwrap.api.Archive;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.WebArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Verifies that reading a session attribute of a distributable web application containing an unmodifiable collection with a null element does not fail.
 * The immutability check of such an attribute passes the null element to each {@link org.wildfly.clustering.server.immutable.Immutability} loaded from the deployment's modules,
 * e.g. {@code org.jboss.as.ejb3.component.stateful.StatefulSessionBeanImmutability}, which is available to every deployment.
 *
 * @author Radoslav Husar
 */
@ExtendWith(ArquillianExtension.class)
public class UnmodifiableCollectionWebTestCase {

    private static final String MODULE_NAME = UnmodifiableCollectionWebTestCase.class.getSimpleName();
    private static final String APPLICATION_NAME = MODULE_NAME + ".war";

    @Deployment(name = DEPLOYMENT_1, testable = false)
    public static Archive<?> deployment() {
        WebArchive war = ShrinkWrap.create(WebArchive.class, APPLICATION_NAME);
        war.addClass(UnmodifiableCollectionServlet.class);
        war.setWebXML(SimpleWebTestCase.class.getPackage(), "web.xml");
        return war;
    }

    @Test
    @OperateOnDeployment(DEPLOYMENT_1)
    void test(@ArquillianResource(UnmodifiableCollectionServlet.class) URL baseURL) throws Exception {
        URI uri = UnmodifiableCollectionServlet.createURI(baseURL);

        try (CloseableHttpClient client = TestHttpClientUtils.promiscuousCookieHttpClient()) {
            // Creates the session and stores the attribute
            try (CloseableHttpResponse response = client.execute(new HttpGet(uri))) {
                assertEquals(HttpServletResponse.SC_OK, response.getStatusLine().getStatusCode());
                assertEquals(2, Integer.parseInt(response.getFirstHeader(UnmodifiableCollectionServlet.SIZE_HEADER).getValue()));
            }

            // Reads the attribute from a session that is not yet dirty, which triggers the immutability check
            try (CloseableHttpResponse response = client.execute(new HttpGet(uri))) {
                assertEquals(HttpServletResponse.SC_OK, response.getStatusLine().getStatusCode());
                assertEquals(2, Integer.parseInt(response.getFirstHeader(UnmodifiableCollectionServlet.SIZE_HEADER).getValue()));
            }
        }
    }
}
