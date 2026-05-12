import { Tabs, TabsProps } from 'antd';

type GenericTabsProps = {
  tabs: TabsProps['items'];
  defaultActiveKey?: string;
  activeKey?: string;
  onTabChange?: (key: string) => void;
};

export const GenericTabs = ({
  tabs,
  defaultActiveKey,
  activeKey,
  onTabChange,
}: GenericTabsProps) => {
  const stylesObject: TabsProps['styles'] = {
    header: { backgroundColor: 'transparent', marginBottom: 1 },
    item: { padding: `6px 10px`, fontWeight: 500 },
    indicator: { backgroundColor: 'rgba(255,77,79, 0.3)', height: 4 },
    content: {
      marginLeft: 1,
      backgroundColor: 'white',
      borderBottomLeftRadius: 12,
      borderBottomRightRadius: 12,
    },
  };
  return (
    <Tabs
      defaultActiveKey={defaultActiveKey}
      activeKey={activeKey}
      items={tabs?.map((tab) => ({
        key: tab.key,
        label: tab.label,
        children: tab.children,
      }))}
      size="small"
      type="card"
      styles={stylesObject}
      onChange={onTabChange}
    />
  );
};
