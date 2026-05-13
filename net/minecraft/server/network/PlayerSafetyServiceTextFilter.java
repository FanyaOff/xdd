package net.minecraft.server.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.microsoft.aad.msal4j.ClientCredentialFactory;
import com.microsoft.aad.msal4j.ClientCredentialParameters;
import com.microsoft.aad.msal4j.ConfidentialClientApplication;
import com.microsoft.aad.msal4j.IAuthenticationResult;
import com.microsoft.aad.msal4j.IClientCertificate;
import com.microsoft.aad.msal4j.IClientCredential;
import com.mojang.authlib.GameProfile;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import net.minecraft.util.GsonHelper;

public class PlayerSafetyServiceTextFilter extends ServerTextFilter {
  private final ConfidentialClientApplication client;
  
  private final ClientCredentialParameters clientParameters;
  
  private final Set<String> fullyFilteredEvents;
  
  private final int connectionReadTimeoutMs;
  
  private PlayerSafetyServiceTextFilter(URL chatEndpoint, ServerTextFilter.MessageEncoder chatEncoder, ServerTextFilter.IgnoreStrategy chatIgnoreStrategy, ExecutorService workerPool, ConfidentialClientApplication client, ClientCredentialParameters clientParameters, Set<String> fullyFilteredEvents, int connectionReadTimeoutMs) {
    super(chatEndpoint, chatEncoder, chatIgnoreStrategy, workerPool);
    this.client = client;
    this.clientParameters = clientParameters;
    this.fullyFilteredEvents = fullyFilteredEvents;
    this.connectionReadTimeoutMs = connectionReadTimeoutMs;
  }
  
  public static ServerTextFilter createTextFilterFromConfig(String textFilteringConfig) {
    URL chatEndpoint;
    IClientCertificate certificate;
    ConfidentialClientApplication client;
    JsonObject parsedConfig = GsonHelper.parse(textFilteringConfig);
    URI host = URI.create(GsonHelper.getAsString(parsedConfig, "apiServer"));
    String apiPath = GsonHelper.getAsString(parsedConfig, "apiPath");
    String scope = GsonHelper.getAsString(parsedConfig, "scope");
    String serverId = GsonHelper.getAsString(parsedConfig, "serverId", "");
    String applicationId = GsonHelper.getAsString(parsedConfig, "applicationId");
    String tenantId = GsonHelper.getAsString(parsedConfig, "tenantId");
    String roomId = GsonHelper.getAsString(parsedConfig, "roomId", "Java:Chat");
    String certificatePath = GsonHelper.getAsString(parsedConfig, "certificatePath");
    String certificatePassword = GsonHelper.getAsString(parsedConfig, "certificatePassword", "");
    int hashesToDrop = GsonHelper.getAsInt(parsedConfig, "hashesToDrop", -1);
    int maxConcurrentRequests = GsonHelper.getAsInt(parsedConfig, "maxConcurrentRequests", 7);
    JsonArray fullyFilteredEvents = GsonHelper.getAsJsonArray(parsedConfig, "fullyFilteredEvents");
    Set<String> fullyFilteredEventsSet = new HashSet<>();
    fullyFilteredEvents.forEach(elements -> fullyFilteredEventsSet.add(GsonHelper.convertToString(elements, "filteredEvent")));
    int connectionReadTimeoutMs = GsonHelper.getAsInt(parsedConfig, "connectionReadTimeoutMs", 2000);
    try {
      chatEndpoint = host.resolve(apiPath).toURL();
    } catch (MalformedURLException e) {
      throw new RuntimeException(e);
    } 
    ServerTextFilter.MessageEncoder chatEncoder = (sender, message) -> {
        JsonObject object = new JsonObject();
        object.addProperty("userId", sender.id().toString());
        object.addProperty("userDisplayName", sender.name());
        object.addProperty("server", serverId);
        object.addProperty("room", roomId);
        object.addProperty("area", "JavaChatRealms");
        object.addProperty("data", message);
        object.addProperty("language", "*");
        return object;
      };
    ServerTextFilter.IgnoreStrategy ignoreStrategy = ServerTextFilter.IgnoreStrategy.select(hashesToDrop);
    ExecutorService workerPool = createWorkerPool(maxConcurrentRequests);
    try (InputStream inputStream = Files.newInputStream(Path.of(certificatePath))) {
      certificate = ClientCredentialFactory.createFromCertificate(inputStream, certificatePassword);
    } catch (Exception e) {
      LOGGER.warn("Failed to open certificate file");
      return null;
    } 
    try {
      client = ((ConfidentialClientApplication.Builder)((ConfidentialClientApplication.Builder)ConfidentialClientApplication.builder(applicationId, (IClientCredential)certificate).sendX5c(true).executorService(workerPool)).authority(String.format(Locale.ROOT, "https://login.microsoftonline.com/%s/", tenantId))).build();
    } catch (Exception e) {
      LOGGER.warn("Failed to create confidential client application");
      return null;
    } 
    ClientCredentialParameters parameters = ClientCredentialParameters.builder(Set.of(scope)).build();
    return new PlayerSafetyServiceTextFilter(chatEndpoint, chatEncoder, ignoreStrategy, workerPool, client, parameters, fullyFilteredEventsSet, connectionReadTimeoutMs);
  }
  
  private IAuthenticationResult aquireIAuthenticationResult() {
    return this.client.acquireToken(this.clientParameters).join();
  }
  
  protected void setAuthorizationProperty(HttpURLConnection connection) {
    IAuthenticationResult authenticationResult = aquireIAuthenticationResult();
    connection.setRequestProperty("Authorization", "Bearer " + authenticationResult.accessToken());
  }
  
  protected FilteredText filterText(String message, ServerTextFilter.IgnoreStrategy ignoreStrategy, JsonObject response) {
    JsonObject result = GsonHelper.getAsJsonObject(response, "result", null);
    if (result == null)
      return FilteredText.fullyFiltered(message); 
    boolean filtered = GsonHelper.getAsBoolean(result, "filtered", true);
    if (!filtered)
      return FilteredText.passThrough(message); 
    JsonArray events = GsonHelper.getAsJsonArray(result, "events", new JsonArray());
    for (JsonElement element : (Iterable<JsonElement>)events) {
      JsonObject object = element.getAsJsonObject();
      String event = GsonHelper.getAsString(object, "id", "");
      if (this.fullyFilteredEvents.contains(event))
        return FilteredText.fullyFiltered(message); 
    } 
    JsonArray redactedTextIndices = GsonHelper.getAsJsonArray(result, "redactedTextIndex", new JsonArray());
    return new FilteredText(message, parseMask(message, redactedTextIndices, ignoreStrategy));
  }
  
  protected int connectionReadTimeout() {
    return this.connectionReadTimeoutMs;
  }
}
