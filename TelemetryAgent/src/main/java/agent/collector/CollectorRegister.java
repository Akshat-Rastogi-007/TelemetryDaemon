package agent.collector;

public class CollectorRegister {

    private final Collector collector;

    private volatile boolean enabled = Boolean.TRUE;

    public CollectorRegister(Collector collector, Boolean enabled) {
        this.collector = collector;
        this.enabled = enabled;
    }

    public Collector getCollector(){
        return collector;
    }

    public boolean isEnabled(){
        return enabled;
    }

    public void disable(){
        enabled = Boolean.FALSE;
    }

    public void enable(){
        enabled = Boolean.TRUE;
    }

}
