// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar.versions;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * {@link VersionSource} backed by an artifact's {@code maven-metadata.xml} in a
 * Maven repository.
 *
 * <p>The client issues a single HTTP GET, parses the XML defensively (external
 * entities and DOCTYPE declarations are disabled), and returns the version
 * elements in document order. The default instance targets Maven Central with a
 * five-second timeout.</p>
 */
public final class MavenCentralClient implements VersionSource {

    /** Default Maven Central repository base URL. */
    public static final String DEFAULT_BASE = "https://repo.maven.apache.org/maven2";

    /** HTTP client used for all requests. */
    private final HttpClient http;

    /** Repository base URL without a trailing slash. */
    private final String baseUrl;

    /** Connect and request timeout applied to each lookup. */
    private final Duration timeout;

    /**
     * Creates a client for Maven Central with a five-second timeout.
     */
    public MavenCentralClient() {
        this(DEFAULT_BASE, Duration.ofSeconds(5));
    }

    /**
     * Creates a client for an arbitrary Maven repository.
     *
     * @param baseUrl the repository base URL; a trailing slash is ignored
     * @param timeout the connect and request timeout
     */
    public MavenCentralClient(String baseUrl, Duration timeout) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.timeout = timeout;
        this.http = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Fetches the available versions of an artifact from the repository.
     *
     * <p>The metadata is requested from
     * {@code <baseUrl>/<groupPath>/<artifactId>/maven-metadata.xml}.</p>
     *
     * @param groupId    the Maven group ID
     * @param artifactId the Maven artifact ID
     * @return the versions listed in the metadata, possibly empty
     * @throws IOException if the request fails, returns a non-200 status, or
     *                     the response cannot be parsed
     */
    @Override
    public List<String> versions(String groupId, String artifactId) throws IOException {
        URI uri = URI.create(baseUrl + "/" + groupId.replace('.', '/') + "/" + artifactId + "/maven-metadata.xml");
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("User-Agent", "cedar")
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = response.body()) {
                if (response.statusCode() != 200) {
                    throw new IOException("HTTP " + response.statusCode() + " from " + uri);
                }
                return parse(body);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while fetching " + uri, e);
        }
    }

    /**
     * Parses an artifact {@code maven-metadata.xml} document.
     *
     * @param xml the metadata document stream
     * @return the version entries in document order, possibly empty
     * @throws IOException if the document cannot be parsed
     */
    static List<String> parse(InputStream xml) throws IOException {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            Document doc = factory.newDocumentBuilder().parse(xml);

            List<String> result = new ArrayList<>();
            NodeList containers = doc.getElementsByTagName("versions");
            if (containers.getLength() == 0) {
                return result;
            }
            NodeList children = containers.item(0).getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE && node.getNodeName().equals("version")) {
                    result.add(node.getTextContent().trim());
                }
            }
            return result;
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Could not parse maven-metadata.xml", e);
        }
    }
}