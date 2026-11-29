package com.reelssaver;

import android.app.Activity;
import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.io.File;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ShareReceiverActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();
        String action = intent.getAction();
        String type = intent.getType();

        if (Intent.ACTION_SEND.equals(action) && type != null) {
            if ("text/plain".equals(type)) {

                String sharedText = intent.getStringExtra(Intent.EXTRA_TEXT);

                if (sharedText != null) {
                    Log.d("AutoDownload", "Texto: " + sharedText);

                    String url = extractUrl(sharedText);

                    if (url != null) {
                        Log.d("AutoDownload", "URL: " + url);

                        String platform = detectPlatform(url);

                        if (platform != null) {
                            Log.d("AutoDownload", "Plataforma: " + platform);

                            new AutoDownloadTask().execute(url, platform);
                        }
                    }
                }
            }
        }
        finish();
    }

    private String extractUrl(String text) {
        Pattern pattern = Pattern.compile("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=]+");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group();
        }
        return null;
    }

    private String detectPlatform(String url) {
        if (url.contains("facebook.com") || url.contains("fb.watch")) {
            return "Facebook";
        } else if (url.contains("instagram.com")) {
            return "Instagram";
        } else if (url.contains("tiktok.com")) {
            return "TikTok";
        } else if (url.contains("pinterest.com") || url.contains("pin.it")) {
            return "Pinterest";
        } else if (url.contains("youtube.com") || url.contains("youtu.be")) {
            return "YouTube";
        } else if (url.contains("spotify.com")) {
            return "Spotify";
        }
        return null;
    }

    // ======================================
    // TAREA ASÍNCRONA PARA DESCARGA AUTOMÁTICA
    // ======================================

    private class AutoDownloadTask extends AsyncTask<String, Void, String> {

        private String platform;
        private String videoUrl;

        @Override
        protected String doInBackground(String... params) {
            String link = params[0];
            platform = params[1];
            String apiUrl = "";

            try {
                if (platform.equals("Facebook")) {
                    apiUrl = "https://api.dorratz.com/fbvideo?url=" + URLEncoder.encode(link, "UTF-8");
                } else if (platform.equals("Instagram")) {
                    apiUrl = "https://api.dorratz.com/igdl?url=" + URLEncoder.encode(link, "UTF-8");
                } else if (platform.equals("TikTok")) {
                    apiUrl = "https://api.dorratz.com/v2/tiktok-dl?url=" + URLEncoder.encode(link, "UTF-8");
                } else if (platform.equals("Spotify")) {
                    apiUrl = "https://api.dorratz.com/spotifydl?url=" + URLEncoder.encode(link, "UTF-8");
                } else if (platform.equals("Pinterest")) {
                    link = expandPinterestLink(link);
                    apiUrl = "https://pinterest-video-and-image-downloader.p.rapidapi.com/pinterest?url=" 
                        + URLEncoder.encode(link, "UTF-8");
                } else if (platform.equals("YouTube")) {
                    // YouTube lo añadiremos mas tarde
                    return null;
                }

                HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                if (platform.equals("Pinterest")) {
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                    conn.setRequestProperty("x-rapidapi-host", "pinterest-video-and-image-downloader.p.rapidapi.com");
                    conn.setRequestProperty("x-rapidapi-key", "fca2249571msh9ef1439ba7a7160p18ff24jsn56c35c199451");
                }

                int responseCode = conn.getResponseCode();
                if (responseCode != HttpURLConnection.HTTP_OK) return null;

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                conn.disconnect();

                return sb.toString();

            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }

        private String expandPinterestLink(String shortUrl) {
            try {
                String current = shortUrl;
                for (int i = 0; i < 5; i++) {
                    HttpURLConnection conn = (HttpURLConnection) new URL(current).openConnection();
                    conn.setInstanceFollowRedirects(false);
                    conn.setRequestMethod("HEAD");
                    conn.connect();

                    String redirect = conn.getHeaderField("Location");
                    if (redirect == null) break;

                    if (redirect.contains("pinterest.com/pin/")) {
                        return redirect;
                    }
                    current = redirect;
                }
                return current;
            } catch (Exception e) {
                return shortUrl;
            }
        }

        @Override
        protected void onPostExecute(String result) {
            if (result == null) {
                Log.e("AutoDownload", "Error en la API");
                return;
            }

            try {
                String downloadUrl = null;

                if (platform.equals("Facebook")) {
                    JSONArray array = new JSONArray(result);
                    if (array.length() > 0) {
                        downloadUrl = array.getJSONObject(0).getString("url");
                    }
                } else if (platform.equals("Instagram")) {
                    JSONObject root = new JSONObject(result);
                    JSONArray data = root.getJSONArray("data");
                    if (data.length() > 0) {
                        downloadUrl = data.getJSONObject(0).getString("url");
                    }
                } else if (platform.equals("TikTok")) {
                    JSONObject root = new JSONObject(result);
                    JSONObject data = root.getJSONObject("data");
                    JSONObject media = data.getJSONObject("media");

                    if (media.has("org")) {
                        downloadUrl = media.getString("org");
                    } else if (media.has("hd")) {
                        downloadUrl = media.getString("hd");
                    } else if (media.has("wm")) {
                        downloadUrl = media.getString("wm");
                    }
                } else if (platform.equals("Pinterest")) {
                    JSONObject root = new JSONObject(result);
                    if (root.optBoolean("success", false)) {
                        JSONObject data = root.getJSONObject("data");
                        downloadUrl = data.getString("url");
                    }
                } else if (platform.equals("Spotify")) {
                    JSONObject obj = new JSONObject(result);
                    downloadUrl = obj.getString("download_url");
                }

                if (downloadUrl != null) {
                    iniciarDescarga(downloadUrl, platform);
                } else {
                    Log.e("AutoDownload", "No se encontró URL de descarga");
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private void iniciarDescarga(String url, String platform) {
            try {
                String extension = ".mp4";
                if (url.contains(".mp3") || url.contains("audio")) {
                    extension = ".mp3";
                } else if (url.contains(".m4a")) {
                    extension = ".m4a";
                }
                
                String fileName = platform.toLowerCase() + "_" + System.currentTimeMillis() + extension;
                String relativePath = "Reels Saver/" + platform + "/" + fileName;

                File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File reelsFolder = new File(downloads, "Reels Saver");
                if (!reelsFolder.exists()) reelsFolder.mkdirs();

                File subFolder = new File(reelsFolder, platform);
                if (!subFolder.exists()) subFolder.mkdirs();

                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                request.setTitle("Descargando " + platform);
                request.setDescription("Guardando en " + relativePath);
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, relativePath);

                DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                manager.enqueue(request);

                mostrarNotificacion("Descarga iniciada", platform + " se está descargando");

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        private void mostrarNotificacion(String titulo, String mensaje) {
          final NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            Notification.Builder builder;

         final int notificationId = (int) System.currentTimeMillis();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                String channelId = "autodownload_channel";
                NotificationChannel channel = new NotificationChannel(channelId, "Auto Descargas", NotificationManager.IMPORTANCE_LOW);
                manager.createNotificationChannel(channel);
                builder = new Notification.Builder(ShareReceiverActivity.this, channelId);
            } else {
                builder = new Notification.Builder(ShareReceiverActivity.this);
            }

            builder.setContentTitle(titulo)
                .setContentText(mensaje)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setAutoCancel(true) 
                .setTimeoutAfter(3000); 

                manager.notify(notificationId, builder.build());

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                new android.os.Handler().postDelayed(new Runnable() {
                        @Override
                        public void run() {
                           manager.cancel(notificationId);
                        }
                    }, 3000);
                }
            }
         }
      }
