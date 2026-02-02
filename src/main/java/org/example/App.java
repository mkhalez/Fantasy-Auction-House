package org.example;

import com.sun.net.httpserver.HttpServer;
import org.example.tools.HibernateUtil;

import java.io.IOException;

public class App
{
    public static void main(String[] args)
    {
        try {
            HibernateUtil.start();
            HttpServerExecutor.start();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
