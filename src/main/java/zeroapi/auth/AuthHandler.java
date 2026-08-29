package zeroapi.auth;
import java.net.http.HttpRequest;
import java.util.*;
public interface AuthHandler {
 void apply(HttpRequest.Builder request);
 default void apply(Map<String,String> headers){HttpRequest.Builder b=HttpRequest.newBuilder();apply(b);/* handlers may override header application */ }
 static AuthHandler from(Map<String,Object> c){if(c==null)return b->{};String type=String.valueOf(c.getOrDefault("type","")).toLowerCase(Locale.ROOT);return switch(type){case"basic"->new BasicAuthHandler(String.valueOf(c.getOrDefault("username","")),String.valueOf(c.getOrDefault("password","")));case"bearer","oauth","oauth2"->new BearerAuthHandler(String.valueOf(c.getOrDefault("token",c.getOrDefault("accessToken",""))));case"api-key","apikey","api_key"->new ApiKeyAuthHandler(String.valueOf(c.getOrDefault("name",c.getOrDefault("key","X-API-Key"))),String.valueOf(c.getOrDefault("value","")));default->b->{String key=String.valueOf(c.getOrDefault("key",""));String value=String.valueOf(c.getOrDefault("value",""));if(!key.isEmpty())b.header(key,value);};};}
}
