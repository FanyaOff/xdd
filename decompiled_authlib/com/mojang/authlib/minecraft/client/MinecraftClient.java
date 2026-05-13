package com.mojang.authlib.minecraft.client;

import com.mojang.authlib.exceptions.MinecraftClientException;
import com.mojang.authlib.exceptions.MinecraftClientHttpException;
import com.mojang.authlib.yggdrasil.response.ErrorResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.annotation.Nullable;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.Validate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MinecraftClient {
   private static final Logger LOGGER = LoggerFactory.getLogger(MinecraftClient.class);
   public static final int CONNECT_TIMEOUT_MS = 5000;
   public static final int READ_TIMEOUT_MS = 5000;
   private static final int HTTP_NOT_MODIFIED = 304;
   @Nullable
   private final String accessToken;
   private final Proxy proxy;
   private final ObjectMapper objectMapper = ObjectMapper.create();

   public MinecraftClient(@Nullable String accessToken, Proxy proxy) {
      this.accessToken = accessToken;
      this.proxy = (Proxy)Validate.notNull(proxy);
   }

   public static MinecraftClient unauthenticated(Proxy proxy) {
      return new MinecraftClient(null, proxy);
   }

   @Nullable
   public <T> T get(URL url, Class<T> responseClass) {
      Validate.notNull(url);
      Validate.notNull(responseClass);
      HttpURLConnection connection = this.getInternal(url, null);
      return this.readInputStream(url, responseClass, connection);
   }

   public <T> MinecraftClient.ETaggedResponse<T> getWithEtag(URL url, Class<T> responseClass, @Nullable String cachedEtag) {
      Validate.notNull(url);
      Validate.notNull(responseClass);
      HttpURLConnection connection = this.getInternal(url, cachedEtag);
      InputStream inputStream = null;

      try {
         int status = connection.getResponseCode();
         if (status == 304) {
            return new MinecraftClient.ETaggedResponse<>(null, cachedEtag);
         } else {
            String responseEtag = connection.getHeaderField("ETag");
            if (status < 400) {
               inputStream = connection.getInputStream();
               String result = IOUtils.toString(inputStream, StandardCharsets.UTF_8);
               return result.isEmpty()
                  ? new MinecraftClient.ETaggedResponse<>(null, responseEtag)
                  : new MinecraftClient.ETaggedResponse<>(this.objectMapper.readValue(result, responseClass), responseEtag);
            } else {
               throw this.buildHttpException(url, connection, status);
            }
         }
      } catch (IOException e) {
         throw new MinecraftClientException(
            MinecraftClientException.ErrorType.SERVICE_UNAVAILABLE, "Failed to read from " + url + " due to " + e.getMessage(), e
         );
      } finally {
         IOUtils.closeQuietly(inputStream);
      }
   }

   @Nullable
   public <T> T post(URL url, Class<T> responseClass) {
      Validate.notNull(url);
      Validate.notNull(responseClass);
      HttpURLConnection connection = this.postInternal(url, new byte[0]);
      return this.readInputStream(url, responseClass, connection);
   }

   @Nullable
   public <T> T post(URL url, Object body, Class<T> responseClass) {
      Validate.notNull(url);
      Validate.notNull(body);
      Validate.notNull(responseClass);
      String bodyAsJson = this.objectMapper.writeValueAsString(body);
      byte[] postAsBytes = bodyAsJson.getBytes(StandardCharsets.UTF_8);
      HttpURLConnection connection = this.postInternal(url, postAsBytes);
      return this.readInputStream(url, responseClass, connection);
   }

   public <T> MinecraftClient.ETaggedResponse<T> postWithEtag(URL url, Object body, Class<T> responseClass, @Nullable String cachedEtag) {
      Validate.notNull(url);
      Validate.notNull(body);
      Validate.notNull(responseClass);
      String bodyAsJson = this.objectMapper.writeValueAsString(body);
      byte[] postAsBytes = bodyAsJson.getBytes(StandardCharsets.UTF_8);
      HttpURLConnection connection = this.postInternal(url, postAsBytes, cachedEtag);
      return this.readInputStreamWithEtag(url, responseClass, connection, cachedEtag);
   }

   @Nullable
   public <T> T put(URL url, Object body, Class<T> responseClass) {
      Validate.notNull(url);
      Validate.notNull(body);
      Validate.notNull(responseClass);
      String bodyAsJson = this.objectMapper.writeValueAsString(body);
      byte[] bodyAsBytes = bodyAsJson.getBytes(StandardCharsets.UTF_8);
      HttpURLConnection connection = this.putInternal(url, bodyAsBytes);
      return this.readInputStream(url, responseClass, connection);
   }

   @Nullable
   public <T> T delete(URL url, Class<T> responseClass) {
      Validate.notNull(url);
      Validate.notNull(responseClass);
      HttpURLConnection connection = this.deleteInternal(url);
      return this.readInputStream(url, responseClass, connection);
   }

   @Nullable
   private <T> T readInputStream(URL url, Class<T> clazz, HttpURLConnection connection) {
      InputStream inputStream = null;

      try {
         int status = connection.getResponseCode();
         if (status < 400) {
            inputStream = connection.getInputStream();
            String result = IOUtils.toString(inputStream, StandardCharsets.UTF_8);
            return !result.isEmpty() && clazz != Void.class ? this.objectMapper.readValue(result, clazz) : null;
         } else {
            throw this.buildHttpException(url, connection, status);
         }
      } catch (IOException e) {
         throw new MinecraftClientException(
            MinecraftClientException.ErrorType.SERVICE_UNAVAILABLE, "Failed to read from " + url + " due to " + e.getMessage(), e
         );
      } finally {
         IOUtils.closeQuietly(inputStream);
      }
   }

   private <T> MinecraftClient.ETaggedResponse<T> readInputStreamWithEtag(URL url, Class<T> clazz, HttpURLConnection connection, @Nullable String cachedEtag) {
      InputStream inputStream = null;

      try {
         int status = connection.getResponseCode();
         if (status == 304) {
            return new MinecraftClient.ETaggedResponse<>(null, cachedEtag);
         }

         String responseEtag = connection.getHeaderField("ETag");
         if (status < 400) {
            inputStream = connection.getInputStream();
            String result = IOUtils.toString(inputStream, StandardCharsets.UTF_8);
            return !result.isEmpty() && clazz != Void.class
               ? new MinecraftClient.ETaggedResponse<>(this.objectMapper.readValue(result, clazz), responseEtag)
               : new MinecraftClient.ETaggedResponse<>(null, responseEtag);
         }

         String contentType = connection.getContentType();
         inputStream = connection.getErrorStream();
         if (inputStream != null) {
            String result = IOUtils.toString(inputStream, StandardCharsets.UTF_8);
            if (contentType != null && contentType.startsWith("text/html")) {
               LOGGER.error("Got an error with a html body connecting to {}: {}", url.toString(), result);
               throw new MinecraftClientHttpException(status);
            } else {
               ErrorResponse errorResponse = this.objectMapper.readValue(result, ErrorResponse.class);
               throw new MinecraftClientHttpException(status, errorResponse);
            }
         } else {
            throw new MinecraftClientHttpException(status);
         }
      } catch (IOException e) {
         throw new MinecraftClientException(
            MinecraftClientException.ErrorType.SERVICE_UNAVAILABLE, "Failed to read from " + url + " due to " + e.getMessage(), e
         );
      } finally {
         IOUtils.closeQuietly(inputStream);
      }
   }

   private MinecraftClientHttpException buildHttpException(URL url, HttpURLConnection connection, int status) throws IOException {
      InputStream errorStream = connection.getErrorStream();
      if (errorStream == null) {
         return new MinecraftClientHttpException(status);
      }

      try {
         String contentType = connection.getContentType();
         String result = IOUtils.toString(errorStream, StandardCharsets.UTF_8);
         if (contentType != null && contentType.startsWith("text/html")) {
            LOGGER.error("Got an error with a html body connecting to {}: {}", url, result);
            return new MinecraftClientHttpException(status);
         } else {
            ErrorResponse errorResponse = this.objectMapper.readValue(result, ErrorResponse.class);
            return new MinecraftClientHttpException(status, errorResponse);
         }
      } finally {
         IOUtils.closeQuietly(errorStream);
      }
   }

   private HttpURLConnection getInternal(URL url, @Nullable String cachedEtag) {
      HttpURLConnection connection = this.createUrlConnection(url);
      if (this.accessToken != null) {
         connection.setRequestProperty("Authorization", "Bearer " + this.accessToken);
      }

      if (cachedEtag != null) {
         connection.setRequestProperty("If-None-Match", cachedEtag);
      }

      return connection;
   }

   private HttpURLConnection postInternal(URL url, byte[] postAsBytes) {
      return this.postInternal(url, postAsBytes, null);
   }

   private HttpURLConnection postInternal(URL url, byte[] postAsBytes, @Nullable String cachedEtag) {
      HttpURLConnection connection = this.createUrlConnection(url);
      OutputStream outputStream = null;

      try {
         connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
         connection.setRequestProperty("Content-Length", postAsBytes.length + "");
         if (this.accessToken != null) {
            connection.setRequestProperty("Authorization", "Bearer " + this.accessToken);
         }

         if (cachedEtag != null) {
            connection.setRequestProperty("If-None-Match", cachedEtag);
         }

         connection.setRequestMethod("POST");
         connection.setDoOutput(true);
         outputStream = connection.getOutputStream();
         IOUtils.write(postAsBytes, outputStream);
      } catch (IOException io) {
         throw new MinecraftClientException(MinecraftClientException.ErrorType.SERVICE_UNAVAILABLE, "Failed to POST " + url, io);
      } finally {
         IOUtils.closeQuietly(outputStream);
      }

      return connection;
   }

   private HttpURLConnection putInternal(URL url, byte[] bodyAsBytes) {
      HttpURLConnection connection = this.createUrlConnection(url);
      OutputStream outputStream = null;

      try {
         connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
         connection.setRequestProperty("Content-Length", bodyAsBytes.length + "");
         if (this.accessToken != null) {
            connection.setRequestProperty("Authorization", "Bearer " + this.accessToken);
         }

         connection.setRequestMethod("PUT");
         connection.setDoOutput(true);
         outputStream = connection.getOutputStream();
         IOUtils.write(bodyAsBytes, outputStream);
      } catch (IOException io) {
         throw new MinecraftClientException(MinecraftClientException.ErrorType.SERVICE_UNAVAILABLE, "Failed to PUT " + url, io);
      } finally {
         IOUtils.closeQuietly(outputStream);
      }

      return connection;
   }

   private HttpURLConnection deleteInternal(URL url) {
      HttpURLConnection connection = this.createUrlConnection(url);

      try {
         if (this.accessToken != null) {
            connection.setRequestProperty("Authorization", "Bearer " + this.accessToken);
         }

         connection.setRequestMethod("DELETE");
         return connection;
      } catch (IOException io) {
         throw new MinecraftClientException(MinecraftClientException.ErrorType.SERVICE_UNAVAILABLE, "Failed to DELETE " + url, io);
      }
   }

   private HttpURLConnection createUrlConnection(URL url) {
      try {
         LOGGER.debug("Connecting to {}", url);
         HttpURLConnection connection = (HttpURLConnection)url.openConnection(this.proxy);
         connection.setConnectTimeout(5000);
         connection.setReadTimeout(5000);
         connection.setUseCaches(false);
         return connection;
      } catch (IOException io) {
         throw new MinecraftClientException(MinecraftClientException.ErrorType.SERVICE_UNAVAILABLE, "Failed connecting to " + url, io);
      }
   }

   public record ETaggedResponse<T>(@Nullable T body, @Nullable String etag) {
   }
}
