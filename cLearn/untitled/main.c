#include <stdio.h>
#include <string.h>

#define MAXV 10

/* 图的类型：UDG 无向图，DG 有向图 */
typedef enum { UDG, DG } Kind;

/* 邻接矩阵存储的图 */
typedef struct {
    char vex[MAXV][8];    /* 顶点名称 */
    int edge[MAXV][MAXV]; /* 邻接矩阵 */
    int vexnum;           /* 顶点数 */
    int arcnum;           /* 边数或弧数 */
    Kind kind;            /* 图类型 */
} MGraph;

/* 初始化空图 */
void InitGraph(MGraph *g, Kind kind) {
    int i, j;
    g->vexnum = 0;
    g->arcnum = 0;
    g->kind = kind;
    for (i = 0; i < MAXV; i++)
        for (j = 0; j < MAXV; j++)
            g->edge[i][j] = 0;
}

/* 添加顶点，返回其下标 */
int AddVex(MGraph *g, const char *name) {
    strcpy(g->vex[g->vexnum], name);
    return g->vexnum++;
}

/* 添加一条边，无向图同时置对称位置 */
void AddEdge(MGraph *g, int i, int j) {
    g->edge[i][j] = 1;
    if (g->kind == UDG)
        g->edge[j][i] = 1;
    g->arcnum++;
}

/* 输出邻接矩阵 */
void PrintMatrix(const MGraph *g) {
    int i, j;
    printf("    ");
    for (i = 0; i < g->vexnum; i++)
        printf("%4s", g->vex[i]);
    printf("\n");
    for (i = 0; i < g->vexnum; i++) {
        printf("%4s", g->vex[i]);
        for (j = 0; j < g->vexnum; j++)
            printf("%4d", g->edge[i][j]);
        printf("\n");
    }
}

/* 计算并输出各顶点的度 */
void PrintDegree(const MGraph *g) {
    int i, j, out, in;
    for (i = 0; i < g->vexnum; i++) {
        out = in = 0;
        for (j = 0; j < g->vexnum; j++) {
            out += g->edge[i][j]; /* 行和为出度 */
            in += g->edge[j][i];  /* 列和为入度 */
        }
        if (g->kind == UDG)
            printf("%s: 度 = %d\n", g->vex[i], out);
        else
            printf("%s: 出度 = %d, 入度 = %d, 度 = %d\n", g->vex[i], out, in, out + in);
    }
}

int main(void) {
    MGraph ug, dg;
    char *uv[] = {"A", "B", "C", "D", "E", "F"};
    int ue[][2] = {{0, 1}, {0, 2}, {1, 2}, {2, 3}, {3, 4}, {3, 5}, {4, 5}};
    int da[][2] = {{0, 1}, {0, 2}, {1, 3}, {2, 3}, {3, 4}, {4, 0}, {5, 3}, {5, 4}};
    int i;

    /* 无向图 G1：6 个顶点，7 条边 */
    InitGraph(&ug, UDG);
    for (i = 0; i < 6; i++)
        AddVex(&ug, uv[i]);
    for (i = 0; i < 7; i++)
        AddEdge(&ug, ue[i][0], ue[i][1]);
    printf("无向图 G1（顶点数 %d，边数 %d）的邻接矩阵：\n", ug.vexnum, ug.arcnum);
    PrintMatrix(&ug);

    /* 有向图 G2：6 个顶点，8 条弧 */
    InitGraph(&dg, DG);
    for (i = 0; i < 6; i++)
        AddVex(&dg, uv[i]);
    for (i = 0; i < 8; i++)
        AddEdge(&dg, da[i][0], da[i][1]);
    printf("\n有向图 G2（顶点数 %d，弧数 %d）的邻接矩阵：\n", dg.vexnum, dg.arcnum);
    PrintMatrix(&dg);

    printf("\nG2 各顶点的度：\n");
    PrintDegree(&dg);

    printf("\n分析结论：\n");
    printf("1. 无向图的邻接矩阵沿主对角线对称，第 i 行（或第 i 列）非零元素个数即顶点 i 的度。\n");
    printf("2. 有向图的邻接矩阵一般不对称，第 i 行非零元素个数为顶点 i 的出度，\n");
    printf("   第 i 列非零元素个数为顶点 i 的入度，度等于出度与入度之和。\n");

    return 0;
}