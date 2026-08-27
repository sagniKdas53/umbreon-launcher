package com.aol.mobile.sdk.player.http;

import android.os.Handler;
import android.os.Looper;
import com.aol.mobile.sdk.player.utils.IOUtils;
import io.fabric.sdk.android.services.common.AbstractSpiCall;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;

/* loaded from: classes.dex */
public final class HttpService {
    private static final int CONNECT_TIMEOUT = 30000;
    private static final int READ_TIMEOUT = 30000;
    private final Handler uiHandler;
    public final String userAgent;

    public HttpService(Handler handler) {
        this(handler, null);
    }

    public HttpService(Handler handler, String str) {
        if (Looper.getMainLooper() != handler.getLooper()) {
            throw new IllegalArgumentException("Handler must connected to main thread");
        }
        this.uiHandler = handler;
        this.userAgent = str;
    }

    private String makeRequest(String str, String str2, Method method) throws HttpServiceException {
        HttpURLConnection createConnection = createConnection(str, method);
        if (str2 != null) {
            sendData(getBytesFrom(str2), createConnection);
        }
        return receiveResponse(createConnection);
    }

    private byte[] getBytesFrom(String str) throws HttpServiceException {
        try {
            return str.getBytes("utf-8");
        } catch (UnsupportedEncodingException e) {
            throw new HttpServiceException(0, e);
        }
    }

    private String receiveResponse(HttpURLConnection httpURLConnection) throws HttpServiceException {
        try {
            int responseCode = httpURLConnection.getResponseCode();
            InputStream inputStream = null;
            if (responseCode == 200) {
                try {
                    try {
                        inputStream = httpURLConnection.getInputStream();
                        String readAsString = IOUtils.readAsString(inputStream);
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (IOException unused) {
                            }
                        }
                        return readAsString;
                    } catch (IOException e) {
                        throw new HttpServiceException(responseCode, e);
                    }
                } catch (Throwable th) {
                    if (inputStream != null) {
                        try {
                            inputStream.close();
                        } catch (IOException unused2) {
                        }
                    }
                    throw th;
                }
            }
            throw new HttpServiceException(responseCode, null);
        } catch (IOException e2) {
            throw new HttpServiceException(0, e2);
        }
    }

    private HttpURLConnection createConnection(String str, Method method) throws HttpServiceException {
        try {
            HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str).openConnection();
            httpURLConnection.setRequestMethod(method.value);
            String str2 = this.userAgent;
            if (str2 != null) {
                httpURLConnection.setRequestProperty(AbstractSpiCall.HEADER_USER_AGENT, str2);
            }
            httpURLConnection.setReadTimeout(30000);
            httpURLConnection.setConnectTimeout(30000);
            httpURLConnection.setUseCaches(false);
            httpURLConnection.setDoInput(true);
            if (AnonymousClass8.$SwitchMap$com$aol$mobile$sdk$player$http$HttpService$Method[method.ordinal()] == 1) {
                httpURLConnection.setDoOutput(true);
                httpURLConnection.setRequestProperty("charset", "utf-8");
                httpURLConnection.setRequestProperty("Content-Type", AbstractSpiCall.ACCEPT_JSON_VALUE);
            }
            return httpURLConnection;
        } catch (IOException e) {
            throw new HttpServiceException(0, e);
        }
    }

    /* renamed from: com.aol.mobile.sdk.player.http.HttpService$8, reason: invalid class name */
    static /* synthetic */ class AnonymousClass8 {
        static final /* synthetic */ int[] $SwitchMap$com$aol$mobile$sdk$player$http$HttpService$Method = new int[Method.values().length];

        static {
            try {
                $SwitchMap$com$aol$mobile$sdk$player$http$HttpService$Method[Method.POST.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
        }
    }

    private void sendData(byte[] bArr, HttpURLConnection httpURLConnection) throws HttpServiceException {
        httpURLConnection.setRequestProperty("Content-Length", Integer.toString(bArr.length));
        OutputStream outputStream = null;
        try {
            try {
                outputStream = httpURLConnection.getOutputStream();
                IOUtils.writeData(bArr, outputStream);
                if (outputStream != null) {
                    try {
                        outputStream.close();
                    } catch (IOException unused) {
                    }
                }
            } catch (IOException e) {
                throw new HttpServiceException(0, e);
            }
        } catch (Throwable th) {
            if (outputStream != null) {
                try {
                    outputStream.close();
                } catch (IOException unused2) {
                }
            }
            throw th;
        }
    }

    public <T, V> void makePost(final String str, final T t, final DataSerializer<T> dataSerializer, final ResponseParser<V> responseParser, final ResponseHandler<V> responseHandler) {
        new Thread(new Runnable() { // from class: com.aol.mobile.sdk.player.http.HttpService.1
            @Override // java.lang.Runnable
            public void run() {
                HttpService.this.asyncProcessRequest(str, t, dataSerializer, responseParser, responseHandler);
            }
        }).start();
    }

    public <V> void makeGet(final String str, final ResponseParser<V> responseParser, final ResponseHandler<V> responseHandler) {
        new Thread(new Runnable() { // from class: com.aol.mobile.sdk.player.http.HttpService.2
            @Override // java.lang.Runnable
            public void run() {
                HttpService.this.asyncProcessRequest(str, responseParser, responseHandler);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public <T, V> void asyncProcessRequest(String str, T t, DataSerializer<T> dataSerializer, ResponseParser<V> responseParser, final ResponseHandler<V> responseHandler) {
        try {
            try {
                processResponse(responseParser, responseHandler, makeRequest(str, dataSerializer.toJson(t), Method.POST));
            } catch (HttpServiceException e) {
                this.uiHandler.post(new Runnable() { // from class: com.aol.mobile.sdk.player.http.HttpService.4
                    @Override // java.lang.Runnable
                    public void run() {
                        responseHandler.onFailure(e);
                    }
                });
            }
        } catch (Exception e2) {
            this.uiHandler.post(new Runnable() { // from class: com.aol.mobile.sdk.player.http.HttpService.3
                @Override // java.lang.Runnable
                public void run() {
                    responseHandler.onFailure(new HttpServiceException(200, e2));
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public <V> void asyncProcessRequest(String str, ResponseParser<V> responseParser, final ResponseHandler<V> responseHandler) {
        try {
            processResponse(responseParser, responseHandler, makeRequest(str, null, Method.GET));
        } catch (HttpServiceException e) {
            this.uiHandler.post(new Runnable() { // from class: com.aol.mobile.sdk.player.http.HttpService.5
                @Override // java.lang.Runnable
                public void run() {
                    responseHandler.onFailure(e);
                }
            });
        }
    }

    private <V> void processResponse(ResponseParser<V> responseParser, final ResponseHandler<V> responseHandler, final String str) {
        try {
            final V parse = responseParser.parse(str);
            this.uiHandler.post(new Runnable() { // from class: com.aol.mobile.sdk.player.http.HttpService.7
                @Override // java.lang.Runnable
                public void run() {
                    responseHandler.onSuccess(parse);
                }
            });
        } catch (Exception e) {
            this.uiHandler.post(new Runnable() { // from class: com.aol.mobile.sdk.player.http.HttpService.6
                @Override // java.lang.Runnable
                public void run() {
                    responseHandler.onFailure(new HttpServiceException(200, e, str));
                }
            });
        }
    }

    private enum Method {
        GET("GET"),
        POST("POST");

        public final String value;

        Method(String str) {
            this.value = str;
        }
    }
}
