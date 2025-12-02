package com.truesight.web;

import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

import jakarta.servlet.MultipartConfigElement;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.awt.*;
import java.io.*;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

/**
 * Embedded Jetty server for mobile camera uploads
 */
public class MobileCameraServer {
    private Server server;
    private int port;
    private Path uploadDir;
    private List<UploadListener> listeners = new ArrayList<>();
    
    public interface UploadListener {
        void onImageUploaded(File imageFile);
    }
    
    public MobileCameraServer(int port) {
        this.port = port;
        this.uploadDir = Paths.get(System.getProperty("user.home"), "TrueSight", "Uploads");
        
        try {
            Files.createDirectories(uploadDir);
        } catch (IOException e) {
            System.err.println("Failed to create upload directory: " + e.getMessage());
        }
    }
    
    public void addUploadListener(UploadListener listener) {
        listeners.add(listener);
    }
    
    public void start() throws Exception {
        server = new Server(port);
        
        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.SESSIONS);
        context.setContextPath("/");
        server.setHandler(context);
        
        // Upload page servlet
        context.addServlet(new ServletHolder(new UploadPageServlet()), "/");
        
        // Upload handler servlet
        ServletHolder uploadServlet = new ServletHolder(new UploadServlet());
        uploadServlet.getRegistration().setMultipartConfig(
            new MultipartConfigElement(uploadDir.toString(), 10485760, 10485760, 262144)
        );
        context.addServlet(uploadServlet, "/upload");
        
        server.start();
        
        // Get all network interface IPs
        List<String> ipAddresses = getAllLocalIPs();
        
        System.out.println("╔════════════════════════════════════════════════════════════╗");
        System.out.println("║  📱 Mobile Camera Server Started                          ║");
        System.out.println("╠════════════════════════════════════════════════════════════╣");
        System.out.println("║  Open on your phone (use the WiFi IP):                     ║");
        System.out.println("║                                                            ║");
        
        for (String ip : ipAddresses) {
            String url = "http://" + ip + ":" + port;
            System.out.println(String.format("║  %-58s ║", url));
        }
        
        System.out.println("║                                                            ║");
        System.out.println("║  💡 Use the IP that starts with your WiFi router's range  ║");
        System.out.println("║     (e.g., 192.168.x.x or 10.0.x.x)                        ║");
        System.out.println("╚════════════════════════════════════════════════════════════╝");
    }
    
    public void stop() throws Exception {
        if (server != null) {
            server.stop();
            System.out.println("Mobile Camera Server stopped");
        }
    }
    
    public boolean isRunning() {
        return server != null && server.isRunning();
    }
    
    public String getAccessURL() {
        try {
            List<String> ips = getAllLocalIPs();
            if (!ips.isEmpty()) {
                // Prefer 192.168.x.x addresses (most common for home WiFi)
                for (String ip : ips) {
                    if (ip.startsWith("192.168.")) {
                        return "http://" + ip + ":" + port;
                    }
                }
                // Otherwise return first available IP
                return "http://" + ips.get(0) + ":" + port;
            }
            return "http://localhost:" + port;
        } catch (Exception e) {
            return "http://localhost:" + port;
        }
    }
    
    /**
     * Get all local IP addresses from all network interfaces
     */
    private List<String> getAllLocalIPs() {
        List<String> ips = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                
                // Skip loopback and inactive interfaces
                if (iface.isLoopback() || !iface.isUp()) {
                    continue;
                }
                
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    
                    // Only include IPv4 addresses
                    if (addr.getAddress().length == 4) {
                        String ip = addr.getHostAddress();
                        // Skip local loopback
                        if (!ip.startsWith("127.")) {
                            ips.add(ip);
                        }
                    }
                }
            }
        } catch (SocketException e) {
            System.err.println("Error getting network interfaces: " + e.getMessage());
            // Fallback to localhost
            try {
                ips.add(InetAddress.getLocalHost().getHostAddress());
            } catch (Exception ex) {
                ips.add("localhost");
            }
        }
        return ips;
    }
    
    /**
     * Servlet that serves the upload page
     */
    class UploadPageServlet extends HttpServlet {
        @Override
        protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
            resp.setContentType("text/html; charset=UTF-8");
            PrintWriter out = resp.getWriter();
            
            out.println("<!DOCTYPE html>");
            out.println("<html lang='en'>");
            out.println("<head>");
            out.println("    <meta charset='UTF-8'>");
            out.println("    <meta name='viewport' content='width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no'>");
            out.println("    <title>TrueSight - Upload DTR</title>");
            out.println("    <style>");
            out.println("        * { margin: 0; padding: 0; box-sizing: border-box; }");
            out.println("        body {");
            out.println("            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;");
            out.println("            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);");
            out.println("            min-height: 100vh;");
            out.println("            display: flex;");
            out.println("            flex-direction: column;");
            out.println("            align-items: center;");
            out.println("            justify-content: center;");
            out.println("            padding: 20px;");
            out.println("        }");
            out.println("        .container {");
            out.println("            background: white;");
            out.println("            border-radius: 20px;");
            out.println("            box-shadow: 0 20px 60px rgba(0,0,0,0.3);");
            out.println("            padding: 40px 30px;");
            out.println("            max-width: 500px;");
            out.println("            width: 100%;");
            out.println("            text-align: center;");
            out.println("        }");
            out.println("        .logo {");
            out.println("            font-size: 48px;");
            out.println("            margin-bottom: 10px;");
            out.println("        }");
            out.println("        h1 {");
            out.println("            color: #333;");
            out.println("            font-size: 28px;");
            out.println("            margin-bottom: 10px;");
            out.println("        }");
            out.println("        .subtitle {");
            out.println("            color: #666;");
            out.println("            font-size: 16px;");
            out.println("            margin-bottom: 30px;");
            out.println("        }");
            out.println("        .upload-area {");
            out.println("            border: 3px dashed #667eea;");
            out.println("            border-radius: 15px;");
            out.println("            padding: 40px 20px;");
            out.println("            margin: 20px 0;");
            out.println("            cursor: pointer;");
            out.println("            transition: all 0.3s;");
            out.println("            background: #f8f9ff;");
            out.println("        }");
            out.println("        .upload-area:hover {");
            out.println("            background: #eef1ff;");
            out.println("            border-color: #764ba2;");
            out.println("        }");
            out.println("        .upload-icon {");
            out.println("            font-size: 64px;");
            out.println("            margin-bottom: 15px;");
            out.println("        }");
            out.println("        .upload-text {");
            out.println("            color: #667eea;");
            out.println("            font-size: 18px;");
            out.println("            font-weight: 600;");
            out.println("            margin-bottom: 8px;");
            out.println("        }");
            out.println("        .upload-hint {");
            out.println("            color: #999;");
            out.println("            font-size: 14px;");
            out.println("        }");
            out.println("        .file-input {");
            out.println("            display: none;");
            out.println("        }");
            out.println("        .or-divider {");
            out.println("            text-align: center;");
            out.println("            margin: 25px 0;");
            out.println("            position: relative;");
            out.println("        }");
            out.println("        .or-divider::before,");
            out.println("        .or-divider::after {");
            out.println("            content: '';");
            out.println("            position: absolute;");
            out.println("            top: 50%;");
            out.println("            width: 40%;");
            out.println("            height: 1px;");
            out.println("            background: #ddd;");
            out.println("        }");
            out.println("        .or-divider::before { left: 0; }");
            out.println("        .or-divider::after { right: 0; }");
            out.println("        .or-divider span {");
            out.println("            background: white;");
            out.println("            padding: 0 15px;");
            out.println("            color: #999;");
            out.println("            font-size: 14px;");
            out.println("        }");
            out.println("        .gallery-btn {");
            out.println("            display: block;");
            out.println("            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);");
            out.println("            color: white;");
            out.println("            padding: 18px 32px;");
            out.println("            border-radius: 10px;");
            out.println("            font-size: 16px;");
            out.println("            font-weight: 600;");
            out.println("            cursor: pointer;");
            out.println("            transition: all 0.3s;");
            out.println("            text-align: center;");
            out.println("            box-shadow: 0 4px 15px rgba(102, 126, 234, 0.4);");
            out.println("        }");
            out.println("        .gallery-btn:hover {");
            out.println("            transform: translateY(-2px);");
            out.println("            box-shadow: 0 6px 20px rgba(102, 126, 234, 0.5);");
            out.println("        }");
            out.println("        #fileInput {");
            out.println("            display: none;");
            out.println("        }");
            out.println("        .preview {");
            out.println("            margin: 20px 0;");
            out.println("            display: none;");
            out.println("        }");
            out.println("        .preview img {");
            out.println("            max-width: 100%;");
            out.println("            border-radius: 10px;");
            out.println("            box-shadow: 0 4px 12px rgba(0,0,0,0.1);");
            out.println("        }");
            out.println("        .btn {");
            out.println("            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);");
            out.println("            color: white;");
            out.println("            border: none;");
            out.println("            padding: 15px 40px;");
            out.println("            border-radius: 10px;");
            out.println("            font-size: 18px;");
            out.println("            font-weight: 600;");
            out.println("            cursor: pointer;");
            out.println("            width: 100%;");
            out.println("            margin-top: 15px;");
            out.println("            transition: transform 0.2s;");
            out.println("            display: none;");
            out.println("        }");
            out.println("        .btn:active {");
            out.println("            transform: scale(0.98);");
            out.println("        }");
            out.println("        .status {");
            out.println("            margin-top: 20px;");
            out.println("            padding: 15px;");
            out.println("            border-radius: 10px;");
            out.println("            font-weight: 600;");
            out.println("            display: none;");
            out.println("        }");
            out.println("        .status.success {");
            out.println("            background: #d4edda;");
            out.println("            color: #155724;");
            out.println("        }");
            out.println("        .status.error {");
            out.println("            background: #f8d7da;");
            out.println("            color: #721c24;");
            out.println("        }");
            out.println("        .loader {");
            out.println("            border: 4px solid #f3f3f3;");
            out.println("            border-top: 4px solid #667eea;");
            out.println("            border-radius: 50%;");
            out.println("            width: 40px;");
            out.println("            height: 40px;");
            out.println("            animation: spin 1s linear infinite;");
            out.println("            margin: 20px auto;");
            out.println("            display: none;");
            out.println("        }");
            out.println("        @keyframes spin {");
            out.println("            0% { transform: rotate(0deg); }");
            out.println("            100% { transform: rotate(360deg); }");
            out.println("        }");
            out.println("    </style>");
            out.println("</head>");
            out.println("<body>");
            out.println("    <div class='container'>");
            out.println("        <div class='logo'>👁️</div>");
            out.println("        <h1>TrueSight</h1>");
            out.println("        <p class='subtitle'>Upload DTR from Camera</p>");
            out.println("        ");
            out.println("        <form id='uploadForm' enctype='multipart/form-data'>");
            out.println("            <div class='upload-area' onclick='document.getElementById(\"fileInput\").click()'>");
            out.println("                <div class='upload-icon'>📸</div>");
            out.println("                <div class='upload-text'>Tap to Capture DTR</div>");
            out.println("                <div class='upload-hint'>Document mode enabled</div>");
            out.println("            </div>");
            out.println("            <input type='file' id='fileInput' name='dtrImage' accept='image/*' capture='environment' class='file-input'>");
            out.println("            ");
            out.println("            <div class='or-divider'>");
            out.println("                <span>OR</span>");
            out.println("            </div>");
            out.println("            ");
            out.println("            <label for='galleryInput' class='gallery-btn'>");
            out.println("                <div>📂 Choose from Gallery</div>");
            out.println("            </label>");
            out.println("            <input type='file' id='galleryInput' name='dtrImage' accept='image/*' class='file-input' style='display: none;'>");
            out.println("            ");
            out.println("            <div class='preview' id='preview'>");
            out.println("                <img id='previewImg' src='' alt='Preview'>");
            out.println("            </div>");
            out.println("            ");
            out.println("            <button type='submit' class='btn' id='uploadBtn'>Upload to TrueSight</button>");
            out.println("        </form>");
            out.println("        ");
            out.println("        <div class='loader' id='loader'></div>");
            out.println("        <div class='status' id='status'></div>");
            out.println("    </div>");
            out.println("    ");
            out.println("    <script>");
            out.println("        const fileInput = document.getElementById('fileInput');");
            out.println("        const galleryInput = document.getElementById('galleryInput');");
            out.println("        const preview = document.getElementById('preview');");
            out.println("        const previewImg = document.getElementById('previewImg');");
            out.println("        const uploadBtn = document.getElementById('uploadBtn');");
            out.println("        const uploadForm = document.getElementById('uploadForm');");
            out.println("        const loader = document.getElementById('loader');");
            out.println("        const status = document.getElementById('status');");
            out.println("        ");
            out.println("        let selectedFile = null;");
            out.println("        ");
            out.println("        function handleFileSelect(file) {");
            out.println("            if (file) {");
            out.println("                selectedFile = file;");
            out.println("                const reader = new FileReader();");
            out.println("                reader.onload = function(e) {");
            out.println("                    previewImg.src = e.target.result;");
            out.println("                    preview.style.display = 'block';");
            out.println("                    uploadBtn.style.display = 'block';");
            out.println("                };");
            out.println("                reader.readAsDataURL(file);");
            out.println("            }");
            out.println("        }");
            out.println("        ");
            out.println("        fileInput.addEventListener('change', function(e) {");
            out.println("            handleFileSelect(e.target.files[0]);");
            out.println("        });");
            out.println("        ");
            out.println("        galleryInput.addEventListener('change', function(e) {");
            out.println("            handleFileSelect(e.target.files[0]);");
            out.println("        });");
            out.println("        ");
            out.println("        uploadForm.addEventListener('submit', function(e) {");
            out.println("            e.preventDefault();");
            out.println("            ");
            out.println("            if (!selectedFile) {");
            out.println("                status.style.display = 'block';");
            out.println("                status.className = 'status error';");
            out.println("                status.textContent = '✗ Please select an image first';");
            out.println("                return;");
            out.println("            }");
            out.println("            ");
            out.println("            const formData = new FormData();");
            out.println("            formData.append('dtrImage', selectedFile);");
            out.println("            ");
            out.println("            uploadBtn.style.display = 'none';");
            out.println("            loader.style.display = 'block';");
            out.println("            status.style.display = 'none';");
            out.println("            ");
            out.println("            fetch('/upload', {");
            out.println("                method: 'POST',");
            out.println("                body: formData");
            out.println("            })");
            out.println("            .then(response => response.json())");
            out.println("            .then(data => {");
            out.println("                loader.style.display = 'none';");
            out.println("                status.style.display = 'block';");
            out.println("                ");
            out.println("                if (data.success) {");
            out.println("                    status.className = 'status success';");
            out.println("                    status.textContent = '✓ ' + data.message;");
            out.println("                    ");
            out.println("                    setTimeout(() => {");
            out.println("                        preview.style.display = 'none';");
            out.println("                        fileInput.value = '';");
            out.println("                        galleryInput.value = '';");
            out.println("                        selectedFile = null;");
            out.println("                        status.style.display = 'none';");
            out.println("                    }, 3000);");
            out.println("                } else {");
            out.println("                    status.className = 'status error';");
            out.println("                    status.textContent = '✗ ' + data.message;");
            out.println("                    uploadBtn.style.display = 'block';");
            out.println("                }");
            out.println("            })");
            out.println("            .catch(error => {");
            out.println("                loader.style.display = 'none';");
            out.println("                status.style.display = 'block';");
            out.println("                status.className = 'status error';");
            out.println("                status.textContent = '✗ Upload failed. Please try again.';");
            out.println("                uploadBtn.style.display = 'block';");
            out.println("            });");
            out.println("        });");
            out.println("    </script>");
            out.println("</body>");
            out.println("</html>");
        }
    }
    
    /**
     * Servlet that handles file uploads
     */
    class UploadServlet extends HttpServlet {
        @Override
        protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
            resp.setContentType("application/json; charset=UTF-8");
            PrintWriter out = resp.getWriter();
            
            try {
                Part filePart = req.getPart("dtrImage");
                
                if (filePart == null) {
                    out.println("{\"success\": false, \"message\": \"No file uploaded\"}");
                    return;
                }
                
                String fileName = "DTR_" + System.currentTimeMillis() + ".jpg";
                Path filePath = uploadDir.resolve(fileName);
                
                try (InputStream input = filePart.getInputStream()) {
                    Files.copy(input, filePath, StandardCopyOption.REPLACE_EXISTING);
                }
                
                File uploadedFile = filePath.toFile();
                System.out.println("📸 Image uploaded: " + uploadedFile.getAbsolutePath());
                
                // Notify listeners
                for (UploadListener listener : listeners) {
                    listener.onImageUploaded(uploadedFile);
                }
                
                out.println("{\"success\": true, \"message\": \"DTR uploaded successfully! Processing on laptop...\"}");
                
            } catch (Exception e) {
                e.printStackTrace();
                out.println("{\"success\": false, \"message\": \"Upload failed: " + e.getMessage() + "\"}");
            }
        }
    }
}
