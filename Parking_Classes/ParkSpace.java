package Parking_Classes;

import java.util.Objects;

public class  ParkSpace
{
    private  boolean isTaken;
    private String ID;
    private Parking belongToWhichParking;

    public ParkSpace(String ID, Parking parkingName)
    {
        this.ID = ID;
        this.isTaken = false;
        this.belongToWhichParking = parkingName;
    }

    public String getID() 
    {
        return ID;
    }

    public boolean isTaken() {
        return isTaken;
    }

    public Parking getBelongToWhichParking() 
    {
        return belongToWhichParking;
    }

    public void setIsTaken(boolean isTaken) 
    {
        this.isTaken = isTaken;
    }

    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
            return true;

        if (!(obj instanceof ParkSpace))
            return false;

        ParkSpace other = (ParkSpace) obj;

        //Objects.equals so null ID or null belongToWhichParking cannot throw NullPointerException
        return Objects.equals(this.ID, other.ID) && Objects.equals(this.belongToWhichParking, other.belongToWhichParking);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(this.belongToWhichParking, this.ID);
    }


   
}