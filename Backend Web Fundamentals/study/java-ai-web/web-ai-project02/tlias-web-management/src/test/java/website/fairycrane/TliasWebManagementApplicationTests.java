package website.fairycrane;

import com.example.HeaderParser;
import com.example.TokenParser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureWebMvc;

import java.util.Arrays;
import java.util.Scanner;

@SpringBootTest
class TliasWebManagementApplicationTests {

    @Autowired
    private HeaderParser headerParser;
    @Test
    void itheimaUtilTest() {
        headerParser.parse();
    }

}
