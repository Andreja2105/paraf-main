package rs.praksa.grafik.GUI.tree;

import rs.praksa.grafik.model.Workspace;
import rs.praksa.grafik.model.WorkspaceNode;

import javax.swing.*;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeModel;

public class WorkspaceTree extends JTree {
    public WorkspaceTree(Workspace workspace){
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(workspace);
        DefaultTreeModel treeModel = new DefaultTreeModel(root);
        setModel(treeModel);
    }
    private DefaultMutableTreeNode buildTree(WorkspaceNode node){
        DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(node);
        for(WorkspaceNode child : node.getChildren()){
            treeNode.add(buildTree(child));
        }
        return treeNode;
    }
}

