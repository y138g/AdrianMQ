import com.adrian.broker.utils.MMapUtil;
import lombok.extern.slf4j.Slf4j;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;

/**
 * @Author: Adrian
 * @Description: mmap工具类测试类 jvm参数：--add-opens java.base/sun.misc=ALL-UNNAMED
 */
@Slf4j
public class TestMMapUtil {

    private MMapUtil mmapUtil;

    private static final String FILE_PATH = "/Users/ygking/IdeaProjects/AdrianMQ/broker/store/pay_topic/00000000";

    /**
     * 运行前执行，初始化工具类，创建文件（若不存在），并将指定文件映射到内存中，大小为0.1M
     * @throws IOException 抛出异常
     */
    @Before
    public void setUp() throws IOException {

        mmapUtil = new MMapUtil();

        java.io.File file = new java.io.File(FILE_PATH);
        if (!file.exists()) {
            file.getParentFile().mkdirs();
            file.createNewFile();
        }

        mmapUtil.loadFileInMMap(FILE_PATH, 0, 1024 * 1024);
    }

    /**
     * 测试写入和读取文件
     */
    @Test
    public void testWriteAndReadFile() {

        String text = "hello world";

        byte[] bytes = text.getBytes();

        mmapUtil.writeContent(0, bytes);

        byte[] content = mmapUtil.readContent(0, bytes.length);

        assert content != null;

        assert content.length == bytes.length;

        assert new String(content).equals(text);

        log.info("[测试用例] testWriteAndReadFile() 通过");
    }

    /**
     * 测试释放内存
     */
    @After
    public void testClean() {

        mmapUtil.clean();

        // 验证清理后的状态
        try {
            // 尝试读取已清理的映射区域应该抛出异常或返回空值
            byte[] content = mmapUtil.readContent(0, 10);
            // 如果能读取到内容，则验证内容是否为空或无效
            assert content == null || content.length == 0;
        } catch (Exception e) {
            // 预期可能会抛出异常
            log.info("清理后访问内存映射区域出现预期异常: {}", e.getMessage());
        }

        log.info("[测试用例] testClean() 通过");

    }

}
