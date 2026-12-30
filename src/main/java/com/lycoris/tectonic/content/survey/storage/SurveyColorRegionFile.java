package com.lycoris.tectonic.content.survey.storage;

import java.nio.file.StandardCopyOption;
import com.lycoris.tectonic.CreateTectonic;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class SurveyColorRegionFile implements AutoCloseable {
    public static final int REGION_SIZE    = 32;
    public static final int CHUNK_SLOTS    = REGION_SIZE * REGION_SIZE;
    public static final int HEADER_BYTES   = CHUNK_SLOTS * 4;
    public static final int PAYLOAD_BYTES  = 256;

    private       FileChannel channel;
    private final int[]       offsets = new int[CHUNK_SLOTS];

    public SurveyColorRegionFile(Path path) throws IOException {
        this.channel = open(path);
        long size = channel.size();
        if (size > 0 && size < HEADER_BYTES) {
            channel.close();
            Files.move(path, path.resolveSibling(path.getFileName() + ".damaged"),
                    StandardCopyOption.REPLACE_EXISTING);
            CreateTectonic.LOGGER.warn("Survey color file {} was cut short, it was set aside", path);
            this.channel = open(path);
            size = 0;
        }

        if (size == 0) {
            writeFully(ByteBuffer.allocate(HEADER_BYTES), 0);
        } else {
            readHeader(size);
        }
    }

    private static FileChannel open(Path path) throws IOException {
        return FileChannel.open(path,
                StandardOpenOption.READ,
                StandardOpenOption.WRITE,
                StandardOpenOption.CREATE);
    }

    public void write(int localX, int localZ, byte[] colors) throws IOException {
        if (colors == null || colors.length != PAYLOAD_BYTES)
            throw new IllegalArgumentException("colors must be exactly 256 bytes");

        int slot   = slot(localX, localZ);
        int offset = offsets[slot] != 0 ? offsets[slot] : (int) channel.size();

        writeFully(ByteBuffer.wrap(colors), offset);
        if (offsets[slot] == 0) {
            writeFully(ByteBuffer.allocate(4).putInt(offset).flip(), (long) slot * 4);
            offsets[slot] = offset;
        }
    }

    private void writeFully(ByteBuffer buf, long position) throws IOException {
        while (buf.hasRemaining()) {
            position += channel.write(buf, position);
        }
    }

    public byte[] read(int localX, int localZ) throws IOException {
        int slot   = slot(localX, localZ);
        int offset = offsets[slot];
        if (offset == 0) return null;

        byte[]     colors = new byte[PAYLOAD_BYTES];
        ByteBuffer buf    = ByteBuffer.wrap(colors);
        int read = 0;
        while (read < PAYLOAD_BYTES) {
            int n = channel.read(buf, offset + read);
            if (n < 0) return null;
            read += n;
        }
        return colors;
    }

    public boolean hasChunk(int localX, int localZ) {
        return offsets[slot(localX, localZ)] != 0;
    }

    @Override
    public void close() throws IOException {
        if (channel != null && channel.isOpen()) {
            channel.force(true);
            channel.close();
        }
    }

    private void readHeader(long size) throws IOException {
        ByteBuffer buf = ByteBuffer.allocate(HEADER_BYTES);
        while (buf.hasRemaining()) {
            if (channel.read(buf, buf.position()) < 0) throw new IOException("Survey color header ended early");
        }
        buf.flip();
        for (int i = 0; i < CHUNK_SLOTS; i++) {
            int offset = buf.getInt();
            if (offset >= HEADER_BYTES && offset + (long) PAYLOAD_BYTES <= size) offsets[i] = offset;
        }
    }

    private static int slot(int localX, int localZ) {
        return localX + localZ * REGION_SIZE;
    }
}