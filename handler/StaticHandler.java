package handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import services.SessionManager;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

public class StaticHandler implements HttpHandler {
    private final Path webRoot;
    private final SessionManager sessionManager;
    
    public StaticHandler(){
        this("ui", null);
    }
    public StaticHandler(String webRootDir){
        this(webRootDir, null);
    }

    public StaticHandler(String webRootDir, SessionManager sessionManager) {
        this.webRoot = Paths.get(webRootDir).toAbsolutePath().normalize();
        this.sessionManager = sessionManager;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException{
        try{
            String rawPath = ex.getRequestURI().getPath();
            if(rawPath == null || rawPath.isEmpty()){
                rawPath =  "/";
            }
            
            if(rawPath.contains("..")){
                sendText(ex, 403, "Forbidden");
                return;
            }

            String decodedPath = URLDecoder.decode(rawPath, StandardCharsets.UTF_8);
            if(decodedPath.contains("..")){
                sendText(ex, 403, "Forbidden");
                return;
            }

            String relativePath = decodedPath.equals("/") ? "login.html" : decodedPath.replaceFirst("^/+", "");

            if(relativePath.isEmpty()){
                relativePath = "login.html";
            }

            if (relativePath.equals("index.html") && !isAuthenticated(ex)) {
                ex.getResponseHeaders().set("Location", "/login.html");
                ex.sendResponseHeaders(302, -1);
                ex.close();
                return;
            }

            Path targetFile = webRoot.resolve(relativePath).normalize();

            if(!targetFile.startsWith(webRoot) || targetFile.equals(webRoot)){
                sendText(ex, 403, "Forbidden");
                return;
            }

            if(!Files.exists(targetFile) || !Files.isRegularFile(targetFile)){
                sendText(ex, 404, "Not Found");
                return;
            }

            byte[] bytes = Files.readAllBytes(targetFile);
            String contentType = detectContentType(targetFile.getFileName().toString());

            ex.getResponseHeaders().set("Content-Type", contentType);
            ex.sendResponseHeaders(200, bytes.length);

            try(OutputStream os = ex.getResponseBody()){
                os.write(bytes);
            }
        }
        catch(Exception e){
                e.printStackTrace();
                if(!ex.getResponseHeaders().containsKey("Content-Type")){
                    sendText(ex, 500, "Server Error");
                }else{
                    ex.close();
                }         
            }   
    }

    //cookie against SessionManger
    private boolean isAuthenticated(HttpExchange ex) {
        if (sessionManager == null) return true;
        String cookieHeader = ex.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader == null || cookieHeader.isBlank()) return false;
        for (String part : cookieHeader.split(";")) {
         String[] kv = part.trim().split("=", 2);
            if (kv.length == 2 && !kv[1].isBlank()) {
                return true;
            }
        }
        return false;
    }

    private String detectContentType(String filename){
        String lower = filename.toLowerCase(Locale.ROOT);
        int dotIndex = lower.lastIndexOf(".");
        String ext = dotIndex >= 0 ? lower.substring(dotIndex + 1) : "";

        return switch(ext){
            case "html", "htm" -> "text/html; charset=UTF-8";
            case "css" -> "text/css; charset=UTF-8";
            case "js", "mjs" -> "application/javascript; charset=UTF-8";
            case "json" -> "application/json; charset=UTF-8";
            case "png" -> "image/png";
            case "svg" -> "image/svg+xml";
            case "jpg", "jpeg" -> "image/jpeg";
            case "ico" -> "image/x-icon";
            default -> "application/octet-stream";
        };
    }
    private void sendText(HttpExchange ex, int statusCode, String message) throws IOException{
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF_8");
        ex.sendResponseHeaders(statusCode, bytes.length);
        try(OutputStream os = ex.getResponseBody()){
            os.write(bytes);
        }
    }
}
