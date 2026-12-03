#include <stdio.h>
#include <stdlib.h>
#include <time.h>

/* 二叉树结点类型 */
typedef struct TreeNode {
    int data;
    struct TreeNode *left;
    struct TreeNode *right;
} TreeNode;

/* 创建新结点 */
static TreeNode *newNode(int data) {
    TreeNode *node = (TreeNode *)malloc(sizeof(TreeNode));
    if (node == NULL) {
        printf("内存分配失败\n");
        exit(1);
    }
    node->data = data;
    node->left = NULL;
    node->right = NULL;
    return node;
}

/* 递归生长随机子树，depth 为当前深度，chain 为还需强制延伸的层数 */
static void growTree(TreeNode *node, int depth, int chain, int maxDepth) {
    if (depth >= maxDepth) {
        return;
    }

    if (chain > 0) {
        /* 随机选择一侧强制延伸，另一侧随机生成分支 */
        if (rand() % 2 == 0) {
            node->left = newNode(rand() % 100);
            growTree(node->left, depth + 1, chain - 1, maxDepth);
            if (rand() % 2 == 0) {
                node->right = newNode(rand() % 100);
                growTree(node->right, depth + 1, 0, maxDepth);
            }
        } else {
            node->right = newNode(rand() % 100);
            growTree(node->right, depth + 1, chain - 1, maxDepth);
            if (rand() % 2 == 0) {
                node->left = newNode(rand() % 100);
                growTree(node->left, depth + 1, 0, maxDepth);
            }
        }
        return;
    }

    /* 按概率随机生成左右子树 */
    if (rand() % 3 != 0) {
        node->left = newNode(rand() % 100);
        growTree(node->left, depth + 1, 0, maxDepth);
    }
    if (rand() % 3 != 0) {
        node->right = newNode(rand() % 100);
        growTree(node->right, depth + 1, 0, maxDepth);
    }
}

/* 随机创建深度大于 5 的二叉树 */
TreeNode *initTree(void) {
    int target = 6 + rand() % 2;
    TreeNode *root = newNode(rand() % 100);
    growTree(root, 1, target - 1, target + 1);
    return root;
}

/* 先序遍历 */
void preOrder(TreeNode *root) {
    if (root == NULL) {
        return;
    }
    printf("%d ", root->data);
    preOrder(root->left);
    preOrder(root->right);
}

/* 中序遍历 */
void inOrder(TreeNode *root) {
    if (root == NULL) {
        return;
    }
    inOrder(root->left);
    printf("%d ", root->data);
    inOrder(root->right);
}

/* 后序遍历 */
void postOrder(TreeNode *root) {
    if (root == NULL) {
        return;
    }
    postOrder(root->left);
    postOrder(root->right);
    printf("%d ", root->data);
}

/* 统计结点总数 */
static int countNodes(TreeNode *root) {
    if (root == NULL) {
        return 0;
    }
    return countNodes(root->left) + countNodes(root->right) + 1;
}

/* 层序遍历 */
void levelOrder(TreeNode *root) {
    if (root == NULL) {
        return;
    }
    int capacity = countNodes(root);
    TreeNode **queue = (TreeNode **)malloc(sizeof(TreeNode *) * capacity);
    if (queue == NULL) {
        printf("内存分配失败\n");
        exit(1);
    }
    int front = 0;
    int rear = 0;
    queue[rear++] = root;
    while (front < rear) {
        TreeNode *cur = queue[front++];
        printf("%d ", cur->data);
        if (cur->left != NULL) {
            queue[rear++] = cur->left;
        }
        if (cur->right != NULL) {
            queue[rear++] = cur->right;
        }
    }
    free(queue);
}

/* 递归收集叶结点到数组 */
static void collectLeaves(TreeNode *root, TreeNode **leaves, int *n) {
    if (root == NULL) {
        return;
    }
    if (root->left == NULL && root->right == NULL) {
        leaves[(*n)++] = root;
        return;
    }
    collectLeaves(root->left, leaves, n);
    collectLeaves(root->right, leaves, n);
}

/* 返回叶结点数组，count 输出叶结点数 */
TreeNode **getLeafNodes(TreeNode *root, int *count) {
    int total = countNodes(root);
    TreeNode **leaves = (TreeNode **)malloc(sizeof(TreeNode *) * total);
    if (leaves == NULL) {
        printf("内存分配失败\n");
        exit(1);
    }
    int n = 0;
    collectLeaves(root, leaves, &n);
    *count = n;
    return leaves;
}

/* 统计二叉树深度 */
int treeDepth(TreeNode *root) {
    if (root == NULL) {
        return 0;
    }
    int leftDepth = treeDepth(root->left);
    int rightDepth = treeDepth(root->right);
    return (leftDepth > rightDepth ? leftDepth : rightDepth) + 1;
}

/* 交换所有结点的左右子树 */
void swapTree(TreeNode *root) {
    if (root == NULL) {
        return;
    }
    TreeNode *temp = root->left;
    root->left = root->right;
    root->right = temp;
    swapTree(root->left);
    swapTree(root->right);
}

/* 释放二叉树全部结点 */
static void destroyTree(TreeNode *root) {
    if (root == NULL) {
        return;
    }
    destroyTree(root->left);
    destroyTree(root->right);
    free(root);
}

/* 打印操作菜单 */
static void printMenu(void) {
    printf("*********************************************\n");
    printf("* 1. 建立二叉链表树                           *\n");
    printf("* 2. 输出二叉树的先序、中序、后序、层序序列       *\n");
    printf("* 3. 统计叶结点数和深度，并输出叶结点            *\n");
    printf("* 4. 交换二叉树中所有结点的左右子树              *\n");
    printf("* 5. 帮助                                   *\n");
    printf("* 6. 退出                                    *\n");
    printf("*********************************************\n");
}

int main(void) {
    srand((unsigned int)time(NULL));
    int select = 0;
    TreeNode* tree = NULL;
    int n = 0;
    // 打印菜单
    printMenu();
    while (1) {
        // 获取键盘输入
        printf("请输入你的选择：");
        scanf("%d",&select);
        switch (select) {
            case 1:
                // 建立二叉链表树
                tree = initTree();
                printf("二叉树建立完成，当前深度: %d\n", treeDepth(tree));
                break;
            case 2:
                // 输出二叉树的先序，中序，后续，层序序列
                // 先序
                printf("先序遍历: ");
                preOrder(tree);
                printf("\n");
                // 中序
                printf("中序遍历: ");
                inOrder(tree);
                printf("\n");
                // 后序
                printf("后序遍历: ");
                postOrder(tree);
                printf("\n");
                // 层序
                printf("层序遍历: ");
                levelOrder(tree);
                printf("\n");
                break;
            case 3: {
                // 统计叶结点数和深度，并输出叶结点
                if (tree == NULL) {
                    printf("请先建立二叉树\n");
                    break;
                }
                TreeNode** node_arr = getLeafNodes(tree,&n);
                printf("叶结点数: %d\n", n);
                printf("叶结点: ");
                for (int i = 0; i < n; i++) {
                    printf("%d ", node_arr[i]->data);
                }
                printf("\n");
                printf("二叉树深度: %d\n", treeDepth(tree));
                free(node_arr);
                break;
            }
            case 4:
                // 交换二叉树中所有节点的左右子树
                swapTree(tree);
                printf("已交换所有节点的左右子树\n");
                break;
            case 5:
                // 帮助
                printMenu();
                break;
            case 6:
                // 退出
                destroyTree(tree);
                exit(0);
                break;
        }
    }
    return 0;
}

