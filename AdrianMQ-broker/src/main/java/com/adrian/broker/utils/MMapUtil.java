package com.adrian.broker.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.reflect.Field;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

/**
 * @Author: Adrian
 * @Description: mmap工具类 支持基于Java的MMap api访问文件能力（文件读写能力）
 * <p>
 * 1. 支持指定的offset文件映射
 * <p>
 * 2. 支持从指定的offset开始读取
 * <p>
 * 3. 支持从指定的offset开始写入
 * <p>
 * 4. 文件映射后内存释放
 */
@Slf4j
public class MMapUtil {

    // 原始文件
    private File file;

    // 映射文件
    private MappedByteBuffer mappedByteBuffer;

    // 文件通道
    private FileChannel fileChannel;

    // 静态初始化 Unsafe 实例
    private static final sun.misc.Unsafe UNSAFE;

    static {
        try {
            Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (sun.misc.Unsafe) f.get(null);
        } catch (Exception e) {
            throw new RuntimeException("Unable to access Unsafe", e);
        }
    }

    /**
     * 指定offset文件映射
     * @param filePath    文件路径
     * @param startOffset 文件映射的起始offset
     * @param mappedSize  文件映射的长度
     */
    public void loadFileInMMap(String filePath, int startOffset, int mappedSize) throws IOException {

        file = new File(filePath);

        if (!file.exists()) {
            log.error("filePath is {} inValid", filePath);
            throw new FileNotFoundException("filePath is " + filePath + "inValid");
        }

        fileChannel = new RandomAccessFile(file, "rw").getChannel();

        mappedByteBuffer = fileChannel.map(FileChannel.MapMode.READ_WRITE, startOffset, mappedSize);
    }

    /**
     * 从指定的offset开始读取内容
     * @param readOffset 读取的起始offset
     * @param size       读取的长度
     * @return 读取的内容
     */
    public byte[] readContent(int readOffset, int size) {

        mappedByteBuffer.position(readOffset);

        byte[] content = new byte[size];

        // 使用get方法直接读取数据到数组中，提高效率
        mappedByteBuffer.get(content, 0, size);

        return content;
    }

    /**
     * 从指定的offset开始写入内容
     * @param writeOffset 写入的起始offset
     * @param content     要写入的内容
     * @param force       是否强制刷盘
     */
    public void writeContent(int writeOffset, byte[] content, boolean force) {

        mappedByteBuffer.position(writeOffset);

        mappedByteBuffer.put(content);

        if (!force) return;

        // 强制刷盘
        log.error("force write");

        mappedByteBuffer.force();
    }

    /**
     * 从指定的offset开始写入内容，默认不进行强制刷盘，刷到page cache中
     * @param writeOffset 写入的起始offset
     * @param content     要写入的内容
     */
    public void writeContent(int writeOffset, byte[] content) {
        writeContent(writeOffset, content, false);
    }

    /**
     * 释放 MappedByteBuffer 映射的内存（JDK21非preview版）
     */
    public void clean() {
        if (mappedByteBuffer == null) return;
        try {
            UNSAFE.invokeCleaner(mappedByteBuffer);
            log.info("Successfully unmapped buffer for file {}", file.getName());
        } catch (Throwable e) {
            log.error("Failed to unmap buffer via Unsafe", e);
        } finally {
            try {
                if (fileChannel != null) fileChannel.close();
            } catch (IOException e) {
                log.error("Failed to close fileChannel", e);
            }
            mappedByteBuffer = null;
        }
    }
}
