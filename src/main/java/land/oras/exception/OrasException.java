/*-
 * =LICENSE=
 * ORAS Java SDK
 * ===
 * Copyright (C) 2024 - 2026 ORAS
 * ===
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * =LICENSEEND=
 */

package land.oras.exception;

import java.util.Locale;
import java.util.Map;
import land.oras.auth.HttpClient;
import land.oras.utils.Const;
import land.oras.utils.JsonUtils;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;

/**
 * Exception for ORAS
 */
@NullMarked
public class OrasException extends RuntimeException {

    /**
     * Logger
     */
    private static final Logger LOG = LoggerFactory.getLogger(OrasException.class);

    /**
     * Possible error response
     */
    private @Nullable Error error;

    /**
     * Status code
     */
    private @Nullable Integer statusCode;

    /**
     * Constructor
     * @param message The message
     */
    public OrasException(String message) {
        super(message);
    }

    /**
     * New exception with a message and a response
     * @param response The response
     */
    public OrasException(HttpClient.ResponseWrapper<String> response) {
        this("Response code: " + response.statusCode());
        this.statusCode = response.statusCode();
        try {
            if (isJson(response.headers())) {
                this.error = parseError(JsonUtils.fromJson(response.response(), JsonNode.class));
                LOG.debug("Parsed error response: {}", error);
            } else {
                LOG.debug("Response content type is not JSON, cannot parse error response");
            }
        } catch (Exception e) {
            LOG.debug("Failed to parse error response", e);
        }
    }

    /**
     * Constructor
     * @param statusCode The status code
     * @param message The message
     */
    public OrasException(int statusCode, String message) {
        this(message);
        this.statusCode = statusCode;
    }

    /**
     * Constructor
     * @param message The message
     * @param cause The cause
     */
    public OrasException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Get the error returned by the registry. If the registry returned several errors, this is the first one.
     * @return The error or null if the response did not contain a valid error
     */
    public @Nullable Error getError() {
        return error;
    }

    /**
     * Get the status code
     * @return The status code
     */
    public Integer getStatusCode() {
        if (statusCode == null) {
            return -1;
        }
        return statusCode;
    }

    private static boolean isJson(Map<String, String> headers) {
        return headers.entrySet().stream()
                .filter(header -> Const.CONTENT_TYPE_HEADER.equalsIgnoreCase(header.getKey()))
                .anyMatch(header -> header.getValue().toLowerCase(Locale.ROOT).contains(Const.DEFAULT_JSON_MEDIA_TYPE));
    }

    /**
     * Parse the errors array defined by the distribution spec, or a single error object
     * @param body The response body
     * @return The first valid error or null if there is none
     */
    private static @Nullable Error parseError(JsonNode body) {
        JsonNode errors = body.path("errors");
        if (!errors.isArray()) {
            return toError(body);
        }
        for (JsonNode node : errors) {
            Error error = toError(node);
            if (error != null) {
                return error;
            }
        }
        return null;
    }

    private static @Nullable Error toError(JsonNode node) {
        String code = toText(node.path("code"));
        if (code == null) {
            return null;
        }
        JsonNode detail = node.has("detail") ? node.path("detail") : node.path("details");
        return new Error(code, toText(node.path("message")), toText(detail));
    }

    private static @Nullable String toText(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) {
            return null;
        }
        return node.isString() ? node.stringValue() : node.toString();
    }
}
