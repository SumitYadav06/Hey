package com.prabhu.heyshri;

import android.content.ContentValues;
import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;

/**
 * Video edit (v7.45) — chhota pakka wala: video trim/cut.
 * Bina re-encode ke MediaExtractor+MediaMuxer se kaat-ta hai,
 * quality waisi ki waisi, tez. Kata hissa keyframe se shuru
 * hota hai (1-2 second idhar-udhar ho sakta hai — sach yahi hai).
 * Photo-se-video/text wala bada edit abhi nahi hai, jhootha
 * vaada nahi.
 */
final class VideoEdit {
    private VideoEdit() {}

    interface Done {
        void onDone(String message);
    }

    /** startSec se endSec tak kaato (endSec<=0 = aakhir tak). */
    static void trim(Context ctx, Uri src, int startSec, int endSec,
                     Done done) {
        final Context app = ctx.getApplicationContext();
        new Thread(() -> {
            String msg;
            try {
                msg = trimInner(app, src, startSec, endSec);
            } catch (Throwable t) {
                msg = "Video nahi kata Boss — dusri video try karo.";
            }
            final String m = msg;
            new android.os.Handler(android.os.Looper.getMainLooper())
                    .post(() -> done.onDone(m));
        }, "video-trim").start();
    }

    private static String trimInner(Context ctx, Uri src, int startSec,
                                    int endSec) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        ex.setDataSource(ctx, src, null);
        int tracks = ex.getTrackCount();
        if (tracks == 0) { ex.release(); return "Video samajh nahi aaya Boss."; }
        File out = new File(ctx.getCacheDir(),
                "heyshri-trim-" + System.currentTimeMillis() + ".mp4");
        MediaMuxer mux = new MediaMuxer(out.getAbsolutePath(),
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        int[] map = new int[tracks];
        for (int i = 0; i < tracks; i++) {
            MediaFormat f = ex.getTrackFormat(i);
            String mime = f.getString(MediaFormat.KEY_MIME);
            if (mime != null && (mime.startsWith("video/")
                    || mime.startsWith("audio/"))) {
                map[i] = mux.addTrack(f);
                ex.selectTrack(i);
            } else {
                map[i] = -1;
            }
        }
        long startUs = Math.max(0, startSec) * 1_000_000L;
        long endUs = endSec > 0 ? endSec * 1_000_000L : Long.MAX_VALUE;
        ex.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
        mux.start();
        ByteBuffer buf = ByteBuffer.allocate(1024 * 1024);
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        long firstPts = -1;
        int written = 0;
        while (true) {
            int track = ex.getSampleTrackIndex();
            if (track < 0) break;
            long pts = ex.getSampleTime();
            if (pts > endUs) break;
            info.offset = 0;
            info.size = ex.readSampleData(buf, 0);
            if (info.size < 0) break;
            if (map[track] >= 0 && pts >= startUs - 2_000_000L) {
                if (firstPts < 0) firstPts = pts;
                info.presentationTimeUs = Math.max(0, pts - firstPts);
                info.flags = (ex.getSampleFlags()
                        & MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                        ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
                mux.writeSampleData(map[track], buf, info);
                written++;
            }
            if (!ex.advance()) break;
        }
        try { mux.stop(); } catch (Throwable ignored) {}
        mux.release();
        ex.release();
        if (written == 0 || out.length() < 1000) {
            out.delete();
            return "Us hisse me video nahi mila Boss — second sahi bolo.";
        }
        String saved = saveToGallery(ctx, out);
        out.delete();
        return saved != null
                ? "Ho gaya Boss ✅ Kata video gallery me hai: " + saved
                : "Video kat gaya Boss, par gallery me save nahi hua.";
    }

    private static String saveToGallery(Context ctx, File file) {
        String name = "HeyShri-trim-" + System.currentTimeMillis() + ".mp4";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Video.Media.DISPLAY_NAME, name);
                v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
                v.put(MediaStore.Video.Media.RELATIVE_PATH,
                        "Movies/HeyShri");
                v.put(MediaStore.Video.Media.IS_PENDING, 1);
                Uri uri = ctx.getContentResolver().insert(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
                if (uri == null) return null;
                try (OutputStream os = ctx.getContentResolver()
                        .openOutputStream(uri);
                     FileInputStream in = new FileInputStream(file)) {
                    byte[] b = new byte[65536];
                    int n;
                    while ((n = in.read(b)) > 0) os.write(b, 0, n);
                }
                v.clear();
                v.put(MediaStore.Video.Media.IS_PENDING, 0);
                ctx.getContentResolver().update(uri, v, null, null);
                return name;
            }
            File dir = new File(ctx.getExternalFilesDir(
                    android.os.Environment.DIRECTORY_MOVIES), "HeyShri");
            dir.mkdirs();
            File dest = new File(dir, name);
            try (OutputStream os = new java.io.FileOutputStream(dest);
                 FileInputStream in = new FileInputStream(file)) {
                byte[] b = new byte[65536];
                int n;
                while ((n = in.read(b)) > 0) os.write(b, 0, n);
            }
            return dest.getAbsolutePath();
        } catch (Throwable t) {
            return null;
        }
    }
}
