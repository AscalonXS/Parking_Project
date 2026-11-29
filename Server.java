import com.sun.net.httpserver.HttpServer;

import DB.UserDao;
import java.net.*;
import java.io.IOException;
// import java.nio.file.*;

import handler.AuthHandler;
import handler.MonitorHandler;
import handler.UserHandler;
import handler.StaticHandler;

import services.ParkingService;
import services.SessionManager;


class Server {

    public static void main(String[] args) 
    {

        try 
        {
        HttpServer serv = HttpServer.create(new InetSocketAddress(8080),0);

        ParkingService parkingService = new ParkingService();
        SessionManager sessionManager = new SessionManager();
        UserDao userDao = new UserDao();

        AuthHandler authHandler = new AuthHandler(parkingService, sessionManager, userDao);
        MonitorHandler monitorHandler = new MonitorHandler(parkingService, sessionManager);
        UserHandler userHandler = new UserHandler(parkingService, sessionManager);

        serv.createContext("/api/login", authHandler);
        serv.createContext("/api/logout", authHandler);
        serv.createContext("/api/me", authHandler);

        serv.createContext("/api/monitor/status", monitorHandler);

        serv.createContext("/api/lots", userHandler);
        serv.createContext("/api/park", userHandler);
        serv.createContext("/api/leave", userHandler);
        serv.createContext("/api/car", userHandler);
        
        serv.createContext("/", new StaticHandler("ui", sessionManager));
        
        serv.start();
        System.out.println("Server started on http://localhost:8080");

        //starts background csv serial listener after server starts
        new ArduinoSerialListener("COM3", parkingService).start();

        } catch (IOException e) 
        {
            e.printStackTrace();
        }     
        

  
    }
}