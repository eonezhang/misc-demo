package cn.tripcrm.cms.server.domain.column;

/** 树被要求长出第三层：创建被拒并说明原因。 */
public class ColumnTreeDepthException extends RuntimeException {

	private final int maxDepth;

	public ColumnTreeDepthException(int maxDepth) {
		super("a column tree nests at most " + maxDepth + " levels");
		this.maxDepth = maxDepth;
	}

	public int maxDepth() {
		return maxDepth;
	}
}
