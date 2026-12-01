#include <stdio.h>

#define MAXLEN 100

// 串数据类型
typedef struct {
    char ch[MAXLEN];
    int length;
} SeqString;

// 创建串
void CreateStr(SeqString *S, const char *str) {
    int i = 0;
    while (str[i] != '\0' && i < MAXLEN) {
        S->ch[i] = str[i];
        i++;
    }
    S->length = i;
}

// 输出串
void PrintStr(SeqString S) {
    for (int i = 0; i < S.length; i++)
        printf("%c", S.ch[i]);
    printf("\n");
}

// BF 模式匹配，从主串第 pos 个字符起查找模式串，输出匹配结果
void BF(SeqString S, int pos, SeqString T) {
    int i = pos - 1;
    int j = 0;
    while (i < S.length && j < T.length) {
        if (S.ch[i] == T.ch[j]) {
            i++;
            j++;
        } else {
            i = i - j + 1;
            j = 0;
        }
    }
    if (j == T.length)
        printf("匹配成功，模式串在主串中的起始位置：%d\n", i - j + 1);
    else
        printf("匹配失败，主串中不存在该模式串\n");
}

int main() {
    SeqString S, T;
    // 创建串
    CreateStr(&S, "ababcabcacbab");
    CreateStr(&T, "abcac");

    // 输出串
    printf("主串 S：");
    PrintStr(S);
    printf("模式串 T：");
    PrintStr(T);

    // BF算法匹配，，，。。
    printf("从第 1 个字符开始匹配：\n");
    BF(S, 1, T);

    printf("从第 8 个字符开始匹配：\n");
    BF(S, 8, T);

    return 0;
}
