package cn.tripcrm.cms.server.domain.tag;

/** 停用标签不可再被新引用选中、也不能作为合并目标：名字仍被它占用，既不会复活也不会新建第二个。 */
public class TagDeactivatedException extends RuntimeException {

	private final String name;

	public TagDeactivatedException(String name) {
		super("tag '" + name + "' is deactivated and cannot be selected for new references"
				+ " or used as a merge target");
		this.name = name;
	}

	public String name() {
		return name;
	}
}
